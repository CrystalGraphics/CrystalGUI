package com.crystalgui.conformance.waapi;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.conformance.Score;

/** The rewritten pages, played into a score. */
public final class WaapiSuite {

    private WaapiSuite() {
    }

    public static void play(Score score) {
        List<WaapiPage> pages = new ArrayList<>(List.of(new PlayStates(), new CancelingAnAnimation(), new FinishingAnAnimation(),
                new PlayingAnAnimation(), new PausingAnAnimation(), new ReversingAnAnimation(), new SettingTheCurrentTime(), new SettingThePlaybackRate(),
                new PerPropertyPage("interpolation", 1), new PerPropertyPage("interpolation", 2), new PerPropertyPage("addition", 1), new PerPropertyPage("addition", 2), new PerPropertyPage("accumulation", 1), new PerPropertyPage("accumulation", 2), new TheCurrentTime(), new UpdatingTheFinishedState(), new ViewportUnitsFill(), new PseudoToDisplayNone(), new EffectStyleChangeEvents(), new AnimationStyleChangeEvents(), new ScrollOverallProgress(), new StartTimeCompat(), new StartTimes(), new Framed(), new AnimationTriggerEvents(), new AnimationRangeInvalid(), new TimelineTriggerConstructor(), new ScrollbarColorInterpolation(), new ResponsiveBoxShadowInherit(), new ResponsiveBackgroundPosition(), new ResponsiveOpacity(), new CopyConstructorRevertLayer(), new DisplayHeld(), new Clamping001(), new RespondsWidth(), new RespondsVerticalAlign(), new RespondsTranslate(), new RespondsTransform(), new RespondsToStyleChange(), new RespondsToInheritedChange(), new RespondsTextIndent(), new RespondsTextSizeAdjust(), new RespondsStrokeDasharray(), new RespondsShapeOutside(), new RespondsShapeMargin(), new RespondsRowGap(), new RespondsRotate(), new RespondsPerspective(), new RespondsOffsetRotate(), new RespondsOffsetDistance(), new RespondsOffsetPath(), new RespondsMinHeight(), new RespondsLineHeight(), new RespondsFontWeight(), new RespondsD(), new RespondsColumnGap(), new RespondsFontSizeAdjust(), new RespondsColumnCount(), new RespondsClip(), new RespondsBoxShadow(), new RespondsBorderWidth(), new RespondsBorderRadius(), new RespondsBorderImageWidth(), new RespondsBaselineShift(), new RespondsBackgroundSize(), new RespondsBackgroundPosition(), new RespondsToFontSizeChanges(), new RespondsToLengthChanges(), new RespondsToColorChanges(), new VisibilityAnimations(), new DiscreteAnimations(), new IterationComposite(), new ReplacedAnimations(), new EffectComposition(), new Clamping(), new ApplyingTheCompositedResult(), new ApplyingInterpolatedTransform(), new ComputedKeyframesShorthands(), new BackgroundShorthand(), new KeyframeExceptions(), new TransformedDistance(), new StepEasingReversed(), new OverlappingKeyframes(), new IntervalDistance(), new EasingWithoutProperty(), new EffectValueContextFilling(), new EffectValueContext(), new AnimatableAnimate(), new KeyframeEffectGetKeyframes(), new ProcessingEasings(), new ProcessingAKeyframesArgument(), new KeyframeEffectSetKeyframes(), new KeyframeEffectConstructor(), new AnimationPlaybackEventConstructor(), new DocumentTimelineStyleChangeEvents(), new DocumentTimelineProperty(), new DocumentTimelineDuration(), new DocumentTimelineConstructor(), new DocumentGetAnimations(), new AnimatableGetAnimations(), new KeyframeEffectCopyConstructor(), new KeyframeEffectTarget(), new KeyframeEffectIterationComposite(), new KeyframeEffectComposite(), new CommitStyles(), new UpdateAndSendEvents(), new UpdateAndSendEventsReplacement(), new Timelines(), new DocumentTimelines(), new UpdateTiming(), new GetComputedTiming(), new TransformedProgress(), new PhasesAndStates(), new LocalTime(), new ActiveTime(), new SimpleIterationProgress(), new CurrentIteration(), new OverallProgress(), new StartTimeInterface(), new ReadyInterface(), new PlayInterface(), new PendingInterface(), new PauseInterface(), new Persist(), new OnRemove(), new OnFinish(), new OnCancel(), new IdInterface(), new Finished(), new EffectInterface(), new Constructor(), new CancelInterface(), new CancelEventOnElementRemoval(), new FinishPromiseAfterReverseDelay(), new SeamlesslyUpdatingThePlaybackRate(), new SettingTheTimeline(), new SettingTheTargetEffect(), new SettingTheStartTime()));
        pages.addAll(List.of(new CssAnimationName(), new CssAnimationId(), new CssAnimationCanceling(), new CssAnimationCompositeOrder(), new CssAnimationPlayState(), new CssAnimationPausing(), new CssAnimationReady(), new CssAnimationFinished(), new CssAnimationCurrentTime(), new CssAnimationStartTime(), new CssAnimationEffect()));
        pages.addAll(List.of(new CssEffectComputedTiming(), new CssEffectUpdateTiming()));
        pages.addAll(List.of(new CssDocumentGetAnimations()));
        pages.addAll(List.of(new CssElementGetAnimations(), new CssElementGetAnimationsChanges(), new CssEffectSetKeyframes(), new CssEffectTarget()));
        pages.addAll(List.of(new CssEffectGetKeyframes()));
        pages.addAll(List.of(new CssEventDispatch()));
        pages.addAll(List.of(new CssEventOrder(), new CssCancelOnRemove(), new CssEventTypes(), new CssEventPseudo()));
        pages.addAll(List.of(new CssDisplayNoneFinished(), new CssDisplayNonePseudo(), new CssDisplayNoneKeeps(), new CssDisplayNoneSubtree(), new CssDisplayNoneToBlock(), new CssDisplayNoneReturns(), new CssImportant(), new CssImportantTransition(), new CssComposition(), new CssCompositionKeyframes()));
        pages.addAll(List.of(new CssIterationCount(), new CssIterationCountCss(), new CssIterationCountCalc(), new CssIterationEvent(), new CssIterationEventPair(), new CssNameInline(), new CssMissingFirst(), new CssMissingLast(), new CssKeyframesCaching(), new CssUnrelatedVariable(), new CssPendingStyle(), new CssRevertRule(), new CssSampleLast(), new CssDisplayContents(), new CssDialog()));
        pages.addAll(List.of(new CssNameComputed(), new CssNameStyle(), new CssKeyframeSelectors(), new CssKeyframeProperties(), new CssBaseResponse(), new CssBaseResponseSiblings(), new CssBaseResponseKeyframes(), new CssVariableAdjusted(), new CssVariableDependent(), new CssUnderlyingChanged(), new CssRevertRuleDynamic(), new CssMultipleFromTo(), new CssNameCase(), new CssForwardsRestyle(), new CssPlayStateAfterEnd(), new CssRestartedCount(), new CssSheetReplaced(), new CssMissingMiddle()));
        pages.addAll(List.of(new CssColorMix(), new CssColorMixTwo(), new CssRelativeColor(), new CssColorOklch(), new CssEventMarker(), new CssDialogBackdrop(), new CssEmptyPseudo(), new CssBeforeInitialBox(), new CssReadyOffscreen(), new CssResponsiveColumnWidth(), new CssResponsiveRuleColor(), new CssKeyframesMoved()));
        pages.addAll(List.of(new CssTransitionCanceling(), new CssTransitionCurrentTime(), new CssTransitionEffect(), new CssTransitionFinished(), new CssTransitionNotCanceling(), new CssTransitionReady(), new CssTransitionStartTime(), new CssTransitionProperty()));
        pages.addAll(List.of(new CssEventsShorthand(), new CssEventsFromNothing(), new CssEventsNegativeDelay(), new CssEventsLists(), new CssEventsRepetition(), new CssEventsPseudo(), new CssEventsDisplayNone(), new CssEventsAnimation(), new CssCancelHidden(), new CssCancelProperty(), new CssCancelMidway(), new CssCancelRemoved(), new CssCancelDocumentChange(), new CssInfiniteCancel(), new CssDurationShorthand(), new CssZeroWithDelay(), new CssRemoveAndChange(), new CssEndEventShorthands(), new CssTimingFunction(), new CssChangeDuration(), new CssPremultiplied(), new CssMoveAfter(), new CssAfterAnimation(), new CssBeforeLoad(), new CssRetarget(), new CssInterruptedCurrentColor(), new CssDiscreteVariable()));
        pages.addAll(List.of(new CssStartingCascade(), new CssStartingBasic(), new CssStartingPseudo(), new CssStartingNone(), new CssStartingRevertLayer(), new CssStartingNames(), new CssStartingContainer(), new CssStartingAdjustment()));
        pages.addAll(List.of(new CssDisconnected(), new CssNotRendered(), new CssNotRenderedPseudo(), new CssNotRenderedMarker(), new CssAfterChangeInherited(), new CssAllLikeNamed()));
        pages.addAll(List.of(new CssTransitionTiming(), new CssTransitionDocumentAnimations(), new CssTransitionElementAnimations(), new CssTransitionTarget(), new CssTransitionSetKeyframes(), new CssTransitionGetKeyframes(), new CssTransitionSizeKeyframes()));
        pages.addAll(List.of(new CssChangingWhile1(), new CssChangingWhile2(), new CssChangingWhile3(), new CssChangingWhile4(), new CssShadowInsertion(), new CssStartingOf(), new CssDiscreteCustom(), new CssNoneNoAnimations(), new CssInheritHeight(), new CssUnchangedPointers(), new CssCurrentColorChange(), new CssBoxSizingRetarget(), new CssEdgeOffset(), new CssZeroOverrides(), new CssReparented(), new CssInertLeaving(), new CssDynamicRoot()));
        pages.addAll(List.of(new CssTransitionShorthand(), new CssTransitionDelays(), new CssTransitionDurations(), new CssTransitionPropertyWide(), new CssTransitionImportant(), new CssBehaviorEvents(), new CssFontSizeUnits(), new CssRootFontSize(), new CssSharedFontSize()));
        pages.addAll(List.of(new CssTransitionDispatch(), new CssTransitionMix(), new CssTransitionMixMany(), new CssTransitionPropertyName(), new CssTryFallback(), new CssStartingParsing()));
        pages.addAll(List.of(new CssAnimatedRootSize(), new CssDisplayNoneTransition(), new CssAnimatedCurrentColor()));
        pages.addAll(TransitionPropertiesPage.pages());
        for (WaapiPage page : pages) {
            page.leftOut.forEach(each -> score.leaveOut(each));
            for (WaapiPage.Case each : page.cases) {
                score.check(page.path, each.name(), () -> {
                    page.fresh();
                    try {
                        each.body().run();
                        return null;
                    } catch (AssertionError e) {
                        return String.valueOf(e.getMessage());
                    }
                });
            }
        }
    }
}
