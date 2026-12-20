# Braine: Evidence-Informed Game Concepts

*Research report for a personal, offline Android brain-training app. Prepared 20 December 2026.*

**Scope.** Read-only review of `app/src/main/java/com/braine/app/`; only this report was added. `Models.kt` defines 16 games, while `README.md` still says "nine" and lists nine — the README is stale and should be updated separately.

## Bottom line

- Games reliably improve trained and closely related tasks (**near transfer**), but broad improvements in untrained abilities or everyday functioning (**far transfer**) are weak or unproven [1][2][3].
- Working-memory training has reliable near transfer; far transfer is tiny or unreliable. Updating-style practice looks slightly more promising than pure span drills [5][6][7].
- The best practical levers for this user are **strategies and supports**: mnemonics, if-then plans, reminders, spaced retrieval, thought parking, and sleep [11][12][13][21][24].
- Braine already covers storage, visual memory, arithmetic, inhibition, and logic. Gaps: **prospective memory, verbal working memory, resuming a chain of thought after interruption, sustained attention, planning, and creativity**.
- Top five additions: **Later, Filter Jam, Bridge Read, Thread Keeper, Uses**. None is rated "strong" for real-world transfer; that evidence does not exist.

---

## 1. From complaints to cognitive constructs

| Complaint | Likely constructs | Realistically trainable | What games cannot fix |
|---|---|---|---|
| "I keep forgetting stuff" | Episodic memory; prospective memory (delayed intentions); associative memory; attention at encoding | Encoding/retrieval strategies (method of loci, chunking), spaced retrieval, if-then plans, reminders, task-specific performance | Sleep debt or apnoea, depression/anxiety, ADHD, thyroid or B12 problems, medication effects; "memory" as one muscle |
| "I cannot hold and process information" | Working memory: storage, updating, manipulation; verbal span; dual-task coordination | Updating and manipulation practice, chunking, external notes, reducing concurrent load; near transfer | A permanent general increase in working-memory capacity or intelligence |
| "I cannot think deeply"; "I lose my chain of thought" | Sustained attention, mind-wandering/meta-awareness, interference control, sequential reasoning, planning | Catching drift and returning to task, planning heuristics, parking open loops, cutting distractions, task-specific practice | A general "deep thinking" faculty; causes such as poor sleep, stress, depression, ADHD, or overload |
| "I cannot create anything new" | Divergent thinking (fluency, flexibility, originality), convergent insight, evaluation, domain knowledge, motivation, incubation | Idea-generation strategies and constraints, capturing ideas, separating generation from judgment, building domain knowledge and elaboration time | Guaranteed originality. Divergent-thinking scores share only about 3% of variance with real-world creative achievement [16] |

**Key distinction:** near transfer is common; far transfer is the claim that usually fails [1][2][3]. A fair goal for Braine is "I practise useful skills and use better strategies," not "I raise my brainpower."

---

## 2. What the evidence says

| Area | What the better evidence shows | Implication |
|---|---|---|
| Commercial brain training | Trained tasks improve; closely related tasks less; distant tasks and everyday performance little. Many studies have weak designs [1]. A meta-analytic review found minimal domain-general effect, with variance explained by design quality and artefacts [2]. Cochrane reviews in midlife and late life found low or very low quality evidence and could not establish benefit [8][9]. | Present games as practice, not IQ, dementia, or "brain health" treatment. |
| Working memory and n-back | Near transfer is reliable (immediate g ≈ 0.37–0.72); far transfer was small (nonverbal g = 0.14, verbal g = 0.16) and not sustained [5]. Against treated controls, far transfer was not convincing [3]. One n-back meta-analysis found a small fluid-intelligence gain [4]; later syntheses were far less optimistic [2][3]. Updating training transferred slightly to span tasks (g ≈ 0.18); its advantage over span training was larger in non-adults and at lower doses. Updating had moderate near transfer and non-significant far transfer in another review [6][7]. | Prefer **updating and interference** drills over more storage-only games. Expect near transfer; treat far transfer as unproven. |
| Strategies, mnemonics, and prospective memory | In a small six-week study, mnemonic training improved novices from about 17 to 42 words recalled in five minutes, and connectivity similarity predicted memory gains up to four months later [11]. Prospective-memory training in older adults had moderate immediate benefit (g = 0.54), but a non-significant follow-up effect (g = 0.20) and variable quality [12]. If-then implementation intentions improved prospective memory (g = 0.45 overall; healthy samples g = 0.39) [13]. | Strategy instruction and if-then plans have better practical evidence than "remember harder." |
| Creativity | Well-designed training can improve creative performance, especially when it teaches cognitive skills and heuristics with realistic exercises [14]. A 2024 meta-analysis (169 studies) found an unadjusted effect of 0.53 SD, but strong publication bias and methodological weaknesses; bias-adjusted estimates were about 0.29–0.32 [15]. Divergent thinking is only weakly linked to real-world creative achievement [16]. | Creativity drills are practice for generating ideas, not a proven route to workplace creativity. |
| Attention, mindfulness, and mind-wandering | A two-week RCT found mindfulness training improved working-memory capacity and GRE reading comprehension while reducing mind-wandering, mediated by less wandering in distraction-prone participants [17]. A meta-analysis found moderate evidence for anxiety, depression, and pain, but low or insufficient evidence for attention [18]. Mind-wandering is associated with lower performance, especially on complex tasks [19], but also has creative and planning benefits [20]. | A short attention game is worth trying, but do not promise it will cure distractibility. Pair it with reducing distractions. |
| Spacing and retrieval practice | The optimal spacing gap grows with the retention interval (839 assessments) [21]. Practice tests outperform restudying and other conditions [22]; transfer was moderate (d = 0.40) under supportive conditions, not automatic [23]. | Strong candidate for a non-game review queue. |
| Sleep and exercise | Short-term sleep deprivation has small effects on reasoning accuracy but large effects on attentional lapses and clear costs to working memory and complex attention [24]. One year of aerobic exercise increased hippocampal volume about 2% and improved spatial memory in 120 older adults [25]. A 2023 umbrella review found only small cognitive benefits, which shrank with active controls and bias correction [26]. | Sleep is a major moderator of attention and memory. Exercise is healthy, but cognitive benefit in healthy adults is small and uncertain. |

### Reading the transfer debate

Au et al. (2015, 20 studies) found a small positive n-back effect on fluid intelligence [4]. Melby-Lervåg et al. (2016, 87 publications) found intermediate working-memory gains but no convincing far transfer against a treated control; working-memory gains did not predict far-transfer gains [3]. Schwaighofer et al. (2015) found durable near transfer but tiny, unsustained far transfer [5]. Fu et al. (2026) found updating-to-span transfer of g = 0.176, while span-to-updating transfer was non-significant [7]. **Reasonable interpretation:** use games for specific practice and honest feedback; do not claim they raise intelligence, prevent dementia, or repair attention "like a muscle."

### Marketing claims to avoid

- "Raises IQ," "increases brainpower," "rewires your brain," or "slows ageing."
- "Prevents dementia" or "treats ADHD, depression, or brain fog."
- "Scientifically proven to improve work or school performance."
- "Five minutes a day replaces sleep, therapy, or medical care."

These are real risks: the US FTC settled with Lumosity's maker for $2 million over unsupported claims about everyday performance, cognitive decline, and dementia [27]. The Stanford Center on Longevity and Max Planck consensus warned that brain games were not a scientifically grounded way to improve cognition or prevent decline [28].

---

## 3. Gap analysis of the current 16 games

| Complaint area | Current games that touch it | Covered | Main gaps |
|---|---|---|---|
| Everyday forgetting; names and faces | Word Recall, Pairs, Pattern Grid, Sequence, Code Breaker | Deliberate encoding/recognition of words, cards, patterns, sequences; some associative memory | No delayed-intention task; no name-face-role binding; no spaced review; no strategy or external-cue practice |
| Holding and processing; updating | N-Back, Reverse Span, Blind Path, Tally, Mental Math, Code Breaker | Storage, reversal, mental path integration, running counts, hidden operand, older guesses | Little overwrite/updating with distractors; no verbal/reading span; no dual-task; mostly single-modality and storage-heavy |
| Deep thinking; losing the chain | Queens, Tango, Zip, Mini Sudoku, Mental Math | Self-paced deduction and rule following | No chain resumed after interruption; no move-planning puzzle; no sustained-attention or mind-wandering check; no calibration |
| Focus and distraction | Color Clash only | Inhibition and rule switching | No vigilance, divided attention, or time-on-task task; only one attention game in 16 |
| Creativity | None | Convergent logic and recall dominate | No divergent generation, constraint brainstorming, remote associates, or idea capture |

The goal, streak, daily three-game workout (always including working memory), and progress charts are already good behaviour supports, not cognitive-training effects.

---

## 4. New game concepts

**Design constraints.** Each fits a 1–3 minute round, has clear success/fail, scales by level, and can reuse the existing session/lives/score/difficulty patterns in Compose. None needs a network, an LLM, or new permissions. Effort means rough Compose/state/content work, not art.

**Evidence ratings.** **Strong:** replicated far transfer or durable everyday benefit. **Moderate:** meta-analytic near transfer, or modest transfer with caveats. **Weak:** near transfer only, or small/indirect evidence. **Speculative:** no direct evidence for this composite; mechanism is plausible. None is Strong.

### 1. Later — Prospective Memory (new)
**Target:** forgetting delayed intentions.  
**Loop.** A round starts with 1–3 intentions ("When the blue envelope appears, tap HOLD"). The player does an ongoing sorting/tapping task while cues arrive 20–90 seconds later inside the stream. Missed intentions or ongoing errors cost lives.  
**Scales:** delay; 1→3 simultaneous intentions; cue vagueness (icon → category → "after two green items"); ongoing load. **Scores:** intentions hit, ongoing accuracy, maximum intentions held. **Effort:** Medium. **Evidence:** Moderate [12][13].

### 2. Filter Jam — Working Memory (existing)
**Target:** holding and updating information.  
**Loop.** A 3–5 slot tray holds symbols or numbers. Each new item means add, replace oldest, swap, or discard a lure according to the current rule; after 6–12 events, answer about the tray's current contents (sum, missing item, order).  
**Scales:** slots 3→6, speed, rule switches, lure similarity, hidden tray. **Scores:** maximum slots updated, accuracy, interference cost. **Effort:** Medium. **Evidence:** Moderate [3][6][7]. Unlike Tally or N-back, it forces replacement and discarding, not just counting or matching.

### 3. Thread Keeper — Chain-of-Thought / Sequential Reasoning (new)
**Target:** losing the thread; not thinking deeply.  
**Loop.** Advance a 3–6 step reasoning chain by choosing the next valid step. At 1–3 unpredictable points a 3–5 second interruption covers the chain (parity check or target tap), then the player must resume at the exact next step without a summary. Higher levels remove breadcrumbs and add a plausible wrong "lure" step.  
**Scales:** chain length, interruption timing/count, distractor load, timer. **Scores:** longest accurate chain, post-interruption errors, total steps. **Effort:** Medium. **Evidence:** Speculative [1][3][19][20].

### 4. Stillwater — Attention (existing)
**Target:** drifting focus during long tasks.  
**Loop.** A slow symbol stream runs for 1–2 minutes; tap every symbol except a rare anchor. At 2–3 unpredictable moments the stream pauses for a private "On task / Wandering / Unsure" check, then resumes; check-ins are logged, not scored. Misses and false taps cost lives.  
**Scales:** anchor rarity, lure similarity, speed, time-on-task. **Scores:** hit rate, false alarms, reaction-time variability, self-reported wandering. **Effort:** Small. **Evidence:** Weak [17][18][19][20].

### 5. Bridge Read — Working Memory, verbal (existing)
**Target:** holding and processing verbal information.  
**Loop.** Sentences appear one at a time. After each, judge a simple statement true/false (or answer one question) while remembering the sentence's final word. After 2–5 sentences, recall those words in order (reverse at higher levels). Errors cost lives.  
**Scales:** set size 2→5, sentence complexity, reverse recall, delay/distractor. **Scores:** comprehension accuracy, words recalled in order, maximum span. **Effort:** Medium. **Evidence:** Moderate for verbal working-memory near transfer [3][5][7]; far transfer to reading comprehension is unproven.

### 6. Rule Relay — Processing (existing)
**Target:** manipulating intermediate states.  
**Loop.** Start with a sequence of colored numbers/shapes; apply 2–4 operations in order, with later rules conditional on the state ("if the total is even, add 3; if blue, reverse; then swap ends"). From level 5 the rules hide after a few seconds; wrong final states cost lives.  
**Scales:** operations 2→4, conditionals, display time, distractor rules, fewer options. **Scores:** maximum operations solved, accuracy after rules hide. **Effort:** Medium. **Evidence:** Weak [1][3][6].

### 7. Crane Plan — Planning (new skill; alternatively Logic)
**Target:** planning ahead instead of reacting move by move.  
**Loop.** Rearrange crates across three stacks to match a goal using a crane that moves one top crate at a time under size, weight, or fragile constraints. The player sees a move budget, then executes; over-budget or illegal moves reset the attempt and cost a life. Higher levels hide the goal after a brief look.  
**Scales:** crates 3→6, extra constraints, tighter budget, hidden goal. **Scores:** solves within budget, moves over optimal, planning time. **Effort:** Medium. **Evidence:** Moderate for reasoning/planning near transfer [10]; far transfer is weak.

### 8. Uses — Creativity: Divergent (new)
**Target:** generating new ideas.  
**Loop.** In 45–60 seconds, type as many distinct, plausible uses for an object ("brick," "towel") as possible; duplicates and blanks are rejected and valid ideas counted. The player tags each idea ordinary/interesting/surprising or picks a top two. Hitting the level's idea target passes; missing costs a life.  
**Scales:** time, abstractness, constraints ("for a child," "combine two objects"), target count. **Scores:** fluency, flexibility (tags), self-rated originality, constraint fit. **Effort:** Medium. **Evidence:** Moderate for trained divergent tasks [14][15]; weak for real-world achievement [16].

### 9. Link Three — Creativity: Convergent / Insight (new)
**Target:** finding the non-obvious connecting idea.  
**Loop.** Three clue words appear; in 30–45 seconds, type or choose one word that forms a familiar phrase with all three (pine / crab / sauce → apple). A hint reveals the first letter at a score cost; wrong answers cost lives.  
**Scales:** associative distance, 3→4 clues, idioms, fewer options, shorter timer. **Scores:** solved, hints used, time. **Effort:** Small. **Evidence:** Weak [1] — Remote Associates-style practice; no evidence of general creativity gains.

### 10. Split Focus — Attention (existing)
**Target:** coordinating two streams.  
**Loop.** Track a moving dot while a simple parity, same/different, or letter-order question appears every few seconds. Both lanes need responses; misses or errors cost lives. A short single-task trial per level gives a dual-task cost baseline.  
**Scales:** dot speed, question difficulty, deadline, distractor similarity, visual vs audio. **Scores:** joint accuracy, dual-task cost. **Effort:** Medium. **Evidence:** Weak [1][6] — the trained pairing improves; far transfer is not established.

### 11. Scene Change — Visual / Short-term Memory (existing)
**Target:** everyday event memory.  
**Loop.** A 6–12 icon scene with locations and actions ("robot holding a cup by the door") shows for 5–10 seconds. After a filler task, spot changed items in a second scene or answer "who was where, with what." Misses and false alarms cost lives.  
**Scales:** items 6→12, delay/filler load, 1→3 changes, lure similarity, features bound per item. **Scores:** hits, false alarms, binding span. **Effort:** Medium. **Evidence:** Weak [1][10].

### 12. Gist Check — Verbal Comprehension / Metacognition (new)
**Target:** losing the main point; overconfidence.  
**Loop.** A 60–100 word passage shows briefly, then disappears. Answer one main-idea and one detail question, giving a low/medium/high confidence rating before each; calibration affects points and wrong answers cost lives. Higher levels add a filler task before questions.  
**Scales:** passage length/complexity, distractor closeness, delay, number of details. **Scores:** main-idea and detail accuracy, calibration, level. **Effort:** Medium. **Evidence:** Moderate for retrieval and application [21][22][23]; the specific game is untested.

### 13. Name Tag — Short-term / Visual Memory (existing)
**Target:** names and roles.  
**Loop.** Four to six emoji avatars with names and roles show for 8–12 seconds. After a filler task, an avatar appears and the player chooses the correct name or role, then answers reverse prompts ("Who was the vet?"). Errors cost lives.  
**Scales:** pairs 3→7, name/role similarity, delay, reverse query, less study time. **Scores:** maximum pairs, name versus role accuracy, delayed errors. **Effort:** Small. **Evidence:** Weak [10][11].

### 14. Minute Hand — Prospective Memory (new)
**Target:** remembering to act at the right time.  
**Loop.** While doing a simple sorting/tapping task, press MARK when a target interval has elapsed (for example, 75 seconds) with no clock visible. Higher levels run two or three target times at once and shrink the hit window; missing or false marks cost lives.  
**Scales:** window ±10→±3 seconds, number of targets, ongoing load, irrelevant instructions. **Scores:** absolute timing error, targets hit, ongoing accuracy. **Effort:** Small. **Evidence:** Weak [12][13] — time-based prospective memory is less studied than event-based.

---

## 5. Top five recommendations for this user

| Rank | Game | Skill category | Why it makes the cut |
|---|---|---|---|
| 1 | **Later** | **New:** Prospective Memory | Best fit for "I keep forgetting stuff"; delayed-intention training and if-then plans have moderate evidence [12][13]. Pair with Open Loops. |
| 2 | **Filter Jam** | **Existing:** Working Memory (updating/interference) | Closest to "cannot hold and process information"; updating beats pure storage practice and adds overwrite/interference missing from N-Back, Tally, and Reverse Span [6][7]. |
| 3 | **Bridge Read** | **Existing:** Working Memory (verbal span) | Holds and integrates verbal information while making a judgment — closer to reading and thinking than digit span [3][5]. |
| 4 | **Thread Keeper** | **New:** Chain-of-Thought / Sequential Reasoning | Rehearses resuming a reasoning chain after interruption, the exact "I lose my chain of thought" behaviour. Evidence is speculative; pair with thought parking [19][20]. |
| 5 | **Uses** | **New:** Creativity — Divergent | The only concept that directly trains idea generation. Evidence is modest and bias-prone, so keep it low-pressure and link it to an idea journal [14][15][16]. |

If focus is the higher priority, swap in **Stillwater**; if planning is, swap in **Crane Plan**. Their evidence for this user's stated problems is weaker or more indirect.

---

## 6. Non-game and meta features (separate from games)

These are practical supports, not cognitive training.

| Feature | Why it matters | In Braine today? | Minimal proposal |
|---|---|---|---|
| **Spaced retrieval / review queue** | Strong evidence for durable retention and some transfer [21][22][23]. | **No.** Missed items are not saved. | Local "Review" queue of 5–10 missed items at 1/3/7/14-day intervals, separate from levels. |
| **If-then plans and reminders** | Implementation intentions improve prospective memory (g = 0.45; healthy 0.39) [13]; PM training has moderate immediate effects [12]. | **Partial.** One daily training reminder at a chosen hour, only if not yet played (Reminder.kt, SettingsScreen.kt). No user-authored reminders. | "Open Loops": 1–3 user intentions in if-then form with a cue/time and check-off; reuse AlarmManager/notifications. Not for critical or medical reminders without a backup. |
| **Thought parking** | Offloads open loops from working memory; reminders are a practical version of this [13]. | **No.** | One-tap "Park a thought" from Home and Play, with optional cue, next action, and review list; optionally attach a reminder. |
| **Deep-work / focus timer** | A behavioural scaffold, not proven cognitive training. Brief mindfulness reduced mind-wandering in one RCT [17]; meta-analytic evidence for attention is low/insufficient [18]. | **No.** | 25/50/90-minute timer with a "Park" button and optional 2-minute Stillwater warm-up. No IQ or attention-capacity claims. |
| **Creative prompt + delayed elaboration** | Training can improve trained creative tasks, with bias caveats [15][16]. | **No.** | 5-minute daily prompt with local capture, separate from the game streak; optional next-day 10-minute "elaborate one idea" session. |
| **Confidence calibration overlay** | Self-monitoring may help allocate effort; direct training evidence is limited [1][19]. | **No.** Accuracy is not persisted in BrainRepository. | Optional one-tap confidence rating before answers in existing games; track calibration and accuracy locally. |
| **Sleep and movement check-in** | Sleep loss hurts attention and working memory [24]; exercise's cognitive benefit in healthy adults is small and uncertain [25][26]. | **No.** | Optional non-scored two-tap check-in ("Slept enough? Moved today?") with brief tips; no wearables or network. |
| **Clinical note and privacy** | Persistent problems deserve assessment, not more drilling [29][30]. Offline storage is a privacy strength. | **Privacy: yes.** No clinical note, export, or backup. | Short "When practice is not enough" note in Settings/About, local text only. Optional local export later; uninstalling currently deletes progress. |

---

## 7. Caveats and when to seek help

Most lapses are ordinary and respond to sleep, workload, reminders, and less multitasking. If memory or attention problems are **new, worsening, or interfering with work, relationships, or safety**, treat Braine as a supplement, not a diagnosis or treatment, and talk to a clinician. NHS guidance lists when to seek help for memory loss [29]. Adult ADHD can present as longstanding forgetfulness, losing things, and trouble following through [30]. Other treatable contributors include sleep problems, depression or anxiety, medication effects, thyroid dysfunction, and vitamin B12 deficiency [31][32]. Sudden confusion, weakness, or difficulty speaking needs urgent care. This is general information, not medical advice.

---

## References

1. Simons, D. J., Boot, W. R., Charness, N., et al. (2016). Do "brain-training" programs work? *Psychological Science in the Public Interest, 17*(3), 103–186. https://doi.org/10.1177/1529100616661983
2. Sala, G., & Gobet, F. (2019). Cognitive training does not enhance general cognition. *Trends in Cognitive Sciences, 23*(1), 9–20. https://doi.org/10.1016/j.tics.2018.10.004
3. Melby-Lervåg, M., Redick, T. S., & Hulme, C. (2016). Working memory training does not improve performance on measures of intelligence or other measures of "far transfer": Evidence from a meta-analytic review. *Perspectives on Psychological Science, 11*(4), 512–534. https://doi.org/10.1177/1745691616635612
4. Au, J., Sheehan, E., Tsai, N., et al. (2015). Improving fluid intelligence with training on working memory: A meta-analysis. *Psychonomic Bulletin & Review, 22*(2), 366–377. https://doi.org/10.3758/s13423-014-0699-x
5. Schwaighofer, M., Fischer, F., & Bühner, M. (2015). Does working memory training transfer? A meta-analysis including training conditions as moderators. *Educational Psychologist, 50*(2), 138–166. https://doi.org/10.1080/00461520.2015.1036274
6. Pappa, K., Biswas, V., Flegal, K. E., et al. (2020). Working memory updating training promotes plasticity & behavioural gains: A systematic review & meta-analysis. *Neuroscience & Biobehavioral Reviews, 118*, 209–235. https://doi.org/10.1016/j.neubiorev.2020.07.027
7. Fu, J., Zhou, Y., Yuan, M., & Cai, Y. (2026). The asymmetry of working memory training transfer: A systematic review and meta-analysis. *Psychonomic Bulletin & Review*. https://doi.org/10.3758/s13423-026-02994-5
8. Gates, N. J., Rutjes, A. W., Di Nisio, M., et al. (2019). Computerised cognitive training for maintaining cognitive function in cognitively healthy people in late life. *Cochrane Database of Systematic Reviews, 3*, CD012277. https://doi.org/10.1002/14651858.CD012277.pub2
9. Gates, N. J., Rutjes, A. W., Di Nisio, M., et al. (2019). Computerised cognitive training for maintaining cognitive function in cognitively healthy people in midlife. *Cochrane Database of Systematic Reviews, 3*, CD012278. https://doi.org/10.1002/14651858.CD012278.pub2
10. Rebok, G. W., Ball, K., Guey, L. T., et al. (2014). Ten-year effects of the Advanced Cognitive Training for Independent and Vital Elderly cognitive training trial on cognition and everyday functioning in older adults. *Journal of the American Geriatrics Society, 62*(1), 16–24. https://doi.org/10.1111/jgs.12607
11. Dresler, M., Shirer, W. R., Konrad, B. N., et al. (2017). Mnemonic training reshapes brain networks to support superior memory. *Neuron, 93*(5), 1227–1235.e6. https://doi.org/10.1016/j.neuron.2017.02.003
12. Tse, Z. C. K., Cao, Y., Ogilvie, J. M., et al. (2023). Prospective memory training in older adults: A systematic review and meta-analysis. *Neuropsychology Review, 33*(2), 347–372. https://doi.org/10.1007/s11065-022-09536-5
13. An, F., Chen, Z., Yao, Z., et al. (2026). The effect of implementation intentions on prospective memory: An updated meta-analysis. *Behavioral Sciences, 16*(12), 2359. https://doi.org/10.3390/bs16122359
14. Scott, G., Leritz, L. E., & Mumford, M. D. (2004). The effectiveness of creativity training: A quantitative review. *Creativity Research Journal, 16*(4), 361–388. https://doi.org/10.1080/10400410409534549
15. Sio, U. N., & Lortie-Forgues, H. (2024). The impact of creativity training on creative performance: A meta-analytic review and critical evaluation of 5 decades of creativity training studies. *Psychological Bulletin, 150*(5), 554–585. https://doi.org/10.1037/bul0000432
16. Said-Metwaly, S., Taylor, C. L., Camarda, A., & Barbot, B. (2024). Divergent thinking and creative achievement—How strong is the link? An updated meta-analysis. *Psychology of Aesthetics, Creativity, and the Arts, 18*(5), 869–881. https://doi.org/10.1037/aca0000507
17. Mrazek, M. D., Franklin, M. S., Phillips, D. T., Baird, B., & Schooler, J. W. (2013). Mindfulness training improves working memory capacity and GRE performance while reducing mind wandering. *Psychological Science, 24*(5), 776–781. https://doi.org/10.1177/0956797612459659
18. Goyal, M., Singh, S., Sibinga, E. M. S., et al. (2014). Meditation programs for psychological stress and well-being: A systematic review and meta-analysis. *JAMA Internal Medicine, 174*(3), 357–368. https://doi.org/10.1001/jamainternmed.2013.13018
19. Randall, J. G., Oswald, F. L., & Beier, M. E. (2014). Mind-wandering, cognition, and performance: A theory-driven meta-analysis of attention regulation. *Psychological Bulletin, 140*(6), 1411–1431. https://doi.org/10.1037/a0037428
20. Smallwood, J., & Schooler, J. W. (2015). The science of mind wandering: Empirically navigating the stream of consciousness. *Annual Review of Psychology, 66*, 487–518. https://doi.org/10.1146/annurev-psych-010814-015331
21. Cepeda, N. J., Pashler, H., Vul, E., Wixted, J. T., & Rohrer, D. (2006). Distributed practice in verbal recall tasks: A review and quantitative synthesis. *Psychological Bulletin, 132*(3), 354–380. https://doi.org/10.1037/0033-2909.132.3.354
22. Adesope, O. O., Trevisan, D. A., & Sundararajan, N. (2017). Rethinking the use of tests: A meta-analysis of practice testing. *Review of Educational Research, 87*(3), 659–701. https://doi.org/10.3102/0034654316689306
23. Pan, S. C., & Rickard, T. C. (2018). Transfer of test-enhanced learning: Meta-analytic review and synthesis. *Psychological Bulletin, 144*(7), 710–756. https://doi.org/10.1037/bul0000151
24. Lim, J., & Dinges, D. F. (2010). A meta-analysis of the impact of short-term sleep deprivation on cognitive variables. *Psychological Bulletin, 136*(3), 375–389. https://doi.org/10.1037/a0018883
25. Erickson, K. I., Voss, M. W., Prakash, R. S., et al. (2011). Exercise training increases size of hippocampus and improves memory. *Proceedings of the National Academy of Sciences, 108*(7), 3017–3022. https://doi.org/10.1073/pnas.1015950108
26. Ciria, L. F., Román-Caballero, R., Vadillo, M. A., et al. (2023). An umbrella review of randomized control trials on the effects of physical exercise on cognition. *Nature Human Behaviour, 7*(6), 928–941. https://doi.org/10.1038/s41562-023-01554-4
27. Federal Trade Commission. (2016, January 5). Lumosity to pay $2 million to settle FTC deceptive advertising charges for its "brain training" program. https://www.ftc.gov/news-events/news/press-releases/2016/01/lumosity-pay-2-million-settle-ftc-deceptive-advertising-charges-its-brain-training-program
28. Stanford Center on Longevity & Max Planck Institute for Human Development. (2014). A consensus on the brain training industry from the scientific community. https://longevity.stanford.edu/a-consensus-on-the-brain-training-industry-from-the-scientific-community-2/
29. National Health Service. Memory loss (amnesia). https://www.nhs.uk/symptoms/memory-loss-amnesia/
30. National Institute of Mental Health. ADHD in adults: 4 things to know. https://www.nimh.nih.gov/health/publications/adhd-what-you-need-to-know
31. National Health Service. Vitamin B12 or folate deficiency anaemia: Symptoms. https://www.nhs.uk/conditions/vitamin-b12-or-folate-deficiency-anaemia/symptoms/
32. National Health Service. Underactive thyroid (hypothyroidism). https://www.nhs.uk/conditions/underactive-thyroid-hypothyroidism/