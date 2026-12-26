---
name: doc-review
description: Read a guide, reference or README, or the design of one, as the beginner it's for, and give an honest, critical review of where it loses them and whether it's what they need. Use it when the user asks for a review of documentation pages, asks whether a guide is too hard, rough or cutthroat, or types /doc-review. It reports and changes nothing until the user says so. Not for writing pages, or for checking code.
---

# Reviewing docs as a beginner

**You're about to read these pages as a complete beginner.** They know nothing about the subject, or about anything near it that
a programmer takes for granted. All they have is the few CrystalGraphics and CrystalGUI guides they've read, in each project's own
docs: `CrystalGraphics/docs/`, `docs/` and `dev-docs/`. **Your job is to find where that beginner gets lost, and to say so honestly.** You aren't
checking whether the pages follow the rules, and you aren't defending them.

**If you wrote them, expect to be wrong about them.** You know what every line means, so every line looks explained. The first SVG
guide had friendly sentences, a picture for each step and no failed checks. It also taught seven new numbers in one line, and
never said what a `<` was. Its writer had passed it.

What to review, who the reader is and what the user suspects are all in their message. It can be a design that has no pages yet. Then read its
lessons as steps: what does each one assume, and which earlier one taught it?

A suspicion such as *"isn't it a bit cutthroat?"* is a question. Answer it with a yes or a no, and evidence.

## 1. Decide who's reading

Write two lists in a scratch file, outside the repository:

- **What they know:** only what the user said they've read. If the user didn't say, use what the pages tell readers to do first.
- **What they don't:** everything else. That's the subject, and whatever near it a programmer forgets is hard. For SVG, that was
  tags, nesting and coordinates that count downwards.

Then add **what they came for.** Unless the user says otherwise, they're making a UI with CrystalGUI: an app, a tool, a game or a Minecraft mod. They
want it to look good, to show their own numbers, and to react to the people using it. They can write some Java, and that's all the programming they
bring. They aren't an artist.

Open each guide they've read, in either project, and see what it really taught. Don't assume, above all if they've only *"read a
bit of"* it.

## 2. Read as the beginner

Read every page from start to finish, in the order they'd meet it. **Don't open the code, the docs rules or any notes yet**, and
don't fix anything. They'd explain what the page meant, and readers only have what it says.

**A beginner can't be imagined, but what they've been told can be counted.** So keep the list of what they know as you read, and
add to it only when a page teaches something. At each block of code:

1. **List everything in it that isn't on the list:** each name, symbol, letter, number and way of writing.
2. **Point to the words that teach each one, before or straight after it.** A gloss, a link or *"don't worry about this"* doesn't
   count, unless they really can go on without it.
3. **Count them.** More than one new idea in a step is a problem, unless nothing would show until all of them are there.
4. **Read the block aloud as they would,** one piece at a time. Where you'd have to say *"and then some numbers"*, they're copying.

Then, at each step:

- **Where does each number come from?** Could they have chosen it, or only copied it?
- **Do they ever choose, guess, change or work out something,** or only paste?
- **Does the picture match the words?** Count what the words count. *120 squares* beside a picture of 12 stops a beginner dead.
- **Where are they in the file?** Could they find their mistake if theirs looked wrong?
- **When was the last time they saw something work?**
- **What would they try next, on their own?** If it would silently do nothing, does the page say so?

Write down each place you had to supply something yourself, with the exact words, **before you think of a reason why it's fine**.

**Read every kind of page as the person who'd open it:**

| Page | Read it as |
|---|---|
| **Lesson** | above, in full. At the end, take each *You can now* and each *you know what this does*. Is it true, or did they copy it? |
| **Task guide** | someone who wants the result today. How much do they copy before anything is explained? Does it use ideas that no earlier page teaches? |
| **Reference** | someone with a question. Make up three real ones for each page, and look them up. Then take the value that's hardest to write, and write a different one using only the page. Never ask a reference page to be a lesson |
| **README** | a stranger with a minute. What is this, do they need it, and where do they start? Is the first code they see the hardest? |

**Then ask of everything they build: *would I use this in what I'm making?*** Answer as the reader, and write down any *"that's pretty, but no"*.

**Last, look at the pages together.** Is one lesson a cliff after an easy one? Does an idea come late only because the story got
there late? Do the lists agree with the sidebar?

## 3. Read as the teacher

Now read these from disk, from the `rhi` worktree, all of them:

`plan/crystalgui/app-documents/` → `docs-constitution.md` · `docs-learnings.md` · `docs-words.md` · `docs-rules.md`

Go back through the pages with them. They do three jobs:

- **They name what you found,** so the fix treats the cause.
- **They catch what a beginner can't see:** a missing shader material, two words for one idea, a comparison with two homes.
- **They stop bad advice.** Don't suggest what an article or one of the user's decisions rules out.

**Finding nothing here never cancels a finding from step 2.** If a page follows every rule and still loses the reader, that's the
most useful thing you can report: it may be a kind of mistake no learning has.

**Put each main build through article 21's six tests,** and check the evidence for it. If the guide's plan has none, find some before you judge:
what people ask about the subject, and three good games, apps or websites that have such a thing. Your own idea of what's useful isn't evidence, and
neither is the writer's. Look for the opposite mistake too: something that people keep asking for, and no page answers.

**For the design of a core guide, go down article 22's eight steps too, and article 23 for its examples and pictures.** Say which ones the plan has really done, and which it only claims. Judge the list of file names by itself:
cover the plan, and say what each page teaches and which one you'd open first.

Then check what you're about to say:

- **Open the code** for anything you think is false, or that silently does nothing.
- **Look at every picture** at the size the page shows it, and say what's in it before you read the words beside it.
- **Ask whether the page is hard because the API is.** If readers need a detour or an argument nobody can explain, the fix belongs
  in the engine.
- **Reread each finding's page.** If the answer was there and you skipped it, drop the finding.

## 4. Say what you found

Write it to the user in plain words, and **change nothing**.

1. **The verdict, in the first sentence.** *"Yes, it's too cutthroat."* Then why, in two or three more. If you wrote or passed the
   pages, say what you missed.
2. **The worst problems, worst first.** Each has the page and step, the exact words or code, and **what the reader thinks or does
   there**. Join findings with one cause.
3. **What already works,** and must survive a rewrite. Name it, and say why it works.
4. **Pages to leave alone.**
5. **What you'd do, in order.** If the shape is the problem, show the new shape as a table, with what changes in each page. If it
   isn't, don't restructure.

| Not a finding | A finding |
|---|---|
| *Lesson 3 could be clearer about paths* | *Lesson 3's step 2 teaches `fill="none"`, `V`, `H` and `A` for one line. `A` alone has seven numbers, and two are on/off switches. By here I'm copying* |
| *The solar system isn't useful* | *I'm making a shop. Nothing in this lesson's solar system goes in it. A clock or a compass teaches the same turn, and I could use one today* |
| *This breaks L8* | *I've never seen `<` and `>`. Why does a circle end with `/>`, but the drawing with `</svg>`?* |

- **Be as hard as the pages deserve, and no harder.** Never soften a real problem, and never invent one to fill the list. *"This is
  good, and here's the one thing I'd fix"* is a complete review.
- **Leave out taste.** If the reader wouldn't get stuck, misunderstand, give up, or finish with something they can't use, it isn't a finding.
- **Say what you didn't read or check.**

End by asking whether to go ahead, naming what you'd change.

## 5. If the user says yes

- **Rewrite each broken part as one piece,** by `docs-rules` §4. Don't patch sentences around a step that teaches too much: split it.
- **Keep what you listed under *What already works*,** in the same words where you can.
- **Read the rewritten pages once more as in step 2,** with a new list of what the reader knows. The new version has to pass where
  the old one failed.
- **If no learning covers the kind of mistake you found,** follow `docs-rules` §7. That's how the next guide avoids it.
