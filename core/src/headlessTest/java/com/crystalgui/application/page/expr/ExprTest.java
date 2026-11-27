package com.crystalgui.application.page.expr;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** A document's expressions: CEL's grammar and rules, the names they read, and their caps. */
public class ExprTest {

    private static final ExprEnv ENV = new ExprEnv() {
        final Map<String, Object> names = Map.of("gold", 12, "carried", 40, "rate", 1.5f, "long", "x".repeat(3000),
                "history", List.of("Deposited 4", "Withdrew 2"), "account", Map.of("owner", "Ann", "gold", 7));

        @Override
        public Object name(String name) {
            return names.containsKey(name) ? names.get(name) : ExprEnv.UNDEFINED;
        }

        @Override
        public String translate(String key, List<Object> args) {
            return key + args;
        }

        @Override
        public Locale locale() {
            return Locale.GERMANY;
        }
    };

    private static Object eval(String source) {
        return Expr.parse(source).eval(ENV);
    }

    private static void refused(String source, String code) {
        try {
            eval(source);
            fail(source + " was not refused");
        } catch (ExprException e) {
            assertEquals(source + ": " + e.getMessage(), code, e.code());
        }
    }

    @Test
    public void arithmeticComparisonAndLogicAreCels() {
        assertEquals(24L, eval("gold * 2"));
        assertEquals(52L, eval("gold + carried"));
        assertEquals(3L, eval("7 / 2"));
        assertEquals(3.5, eval("7.0 / 2.0"));
        assertEquals(true, eval("gold < carried && carried >= 40"));
        assertEquals(true, eval("1 == 1.0"));                 // one number line for equality and order
        assertEquals(true, eval("rate > 1"));
        assertEquals("big", eval("gold > 10 ? 'big' : 'small'"));
        assertEquals(true, eval("'Withdrew 2' in history"));
        assertEquals("Ann", eval("account.owner"));
        assertEquals("Withdrew 2", eval("history[1]"));
        assertEquals(2L, eval("size(history)"));
        assertEquals(2L, eval("history.size()"));
        assertEquals(true, eval("has(account.owner) && !has(account.bank)"));
        assertEquals(false, eval("0.0 / 0.0 < 1.0"));         // NaN orders false
    }

    @Test
    public void errorsAreCelsAndTheLogicOperatorsAbsorbOne() {
        refused("gold + 1.0", ExprException.NO_MATCHING_OVERLOAD);   // no mixed arithmetic: double(gold) + 1.0
        refused("nothing", ExprException.NO_SUCH_FIELD);
        refused("account.bank", ExprException.NO_SUCH_FIELD);
        refused("9223372036854775807 + 1", ExprException.OVERFLOW);
        refused("gold / 0", ExprException.OVERFLOW);
        refused("gold +", ExprException.SYNTAX);
        assertEquals("an error on the side that does not decide is ignored", true, eval("nothing > 1 || gold > 1"));
        assertEquals(false, eval("gold > 99 && nothing > 1"));
        refused("nothing > 1 || gold > 99", ExprException.NO_SUCH_FIELD);
        assertEquals(13.0, eval("double(gold) + 1.0"));
    }

    @Test
    public void namesAreWhatABindingWatches() {
        Expr e = Expr.parse("t('bank.carried', num(carried)) + string(account.gold)");
        assertEquals(Set.of("carried", "account"), e.names());
        assertEquals(Set.of("t", "num", "string"), e.functions());
        assertTrue(Expr.parse("account.gold").isPath());
        assertFalse(Expr.parse("gold + 1").isPath());
    }

    @Test
    public void textIsThePlayersLanguageAndNumbersTheirLocale() {
        assertEquals("bank.balance[12]", eval("t('bank.balance', gold)"));
        assertEquals("12.500", eval("num(12500)"));
        assertEquals("1,50", eval("num(1.5, 2)"));
    }

    @Test
    public void capsHoldAtParseAndAtEvaluation() {
        StringBuilder deep = new StringBuilder();
        for (int i = 0; i < 40; i++) deep.append('(');
        deep.append('1');
        for (int i = 0; i < 40; i++) deep.append(')');
        try {
            Expr.parse(deep.toString());
            fail("nesting past the cap parsed");
        } catch (ExprException e) {
            assertEquals(ExprException.COST, e.code());
        }
        StringBuilder wide = new StringBuilder("1");
        for (int i = 0; i < 600; i++) wide.append(" + 1");
        try {
            Expr.parse(wide.toString());
            fail("nodes past the cap parsed");
        } catch (ExprException e) {
            assertEquals(ExprException.COST, e.code());
        }
        refused("long + long", ExprException.COST);                  // concatenation is the space risk: capped
    }

    @Test
    public void anOnHandlerIsCallsInOrder() {
        List<Expr.Action> actions = Expr.parseActions("send('deposit', gold * 2); push('history')");
        assertEquals(2, actions.size());
        assertEquals("send", actions.get(0).name());
        assertEquals(List.of("deposit", 24L), actions.get(0).values(ENV));
        assertEquals("push", actions.get(1).name());
        try {
            Expr.parseActions("gold + 1");
            fail("a value is not an action");
        } catch (ExprException e) {
            assertEquals(ExprException.SYNTAX, e.code());
        }
    }
}
