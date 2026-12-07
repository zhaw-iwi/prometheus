# Roadmap to the first HRI coordination paper

**Handoff, 7 December 2026.** Start here on branch `experiment/hri-2027-coordination`. The deliverable is a reviewable first draft for the HRI 2027 Late-Breaking Reports (LBR) track, together with rerunnable Python notebooks for its empirical claims. This file is the roadmap. The notebooks, manuscript and independent human coding are future deliverables. The assessment in [codexresponse.txt](codexresponse.txt) records the initial analysis. Use the checks below to reproduce it.

**Working title**

*What Does Thumbs-Up Mean Now? Making Task Agreements Explicit in Human–Robot Coordination.*

## The question and the contribution

How can a person tell which agreement governs a robot's actions, and how can they change it during an activity? A thumbs-up can mean yes under one agreement and no under a later one. If the assistant discusses a swap after the last question, what meaning would govern the next answer? This example connects a familiar gesture to a consequential distinction between discussing, accepting and using a change.

The [poster](../../posters/human-robot-coordination/POSTER.md) frames coordination before, during and after execution as **Agree. Act. Adapt.** Its seven design guidelines concern capabilities, workflow navigation, explicit agreement, persistent commitments, joint grounding, recovery and revision. They arose from design and implementation. PROMETHEUS combines generative dialogue with an explicit state machine. The Coordination Agent records accepted terms, associates actions with the active agreement and permits revision during an activity. The contribution for this paper is the translation of that rationale into an inspectable interaction, illustrated by what people could establish, what the software executed and what people subsequently understood.

The original brief proposed three scenarios and a broader agreement-fidelity study. The **2 December classroom evidence** covers two tasks in a single browser-based condition, v7. Students typed to an assistant on screen. Browser camera detectors supplied observations. No physical robot took part. The guessing game negotiated roles, answer options and a question limit. The sign activity negotiated three questions and yes/no/wait signs. The assigned changes were a different total guessing budget or a swap of the two answer signs while a question was pending. The fictional contextual check-in received no classroom participants. Both waves had the v7 orientation. The more explicit v8 guides and v9 workflow-map comparison belong in the design response and future evaluation. The classroom sessions establish no comparative effect of those changes, physical robot performance, camera accuracy or validation of all seven guidelines. [Paper brief](PAPER_BRIEF.md) · [Study](STUDY.md) · [Scenarios](SCENARIOS.md) · [Classroom and redesign evidence](../../../.agents/COORDINATION_UPDATE_RESULTS.md)

## Start on another device

From a new checkout, run the following with your own GitHub access. In an existing checkout, first inspect `git status --short --branch`, preserve local work, then switch to the named branch and update with `git pull --ff-only`.

```sh
git clone --branch experiment/hri-2027-coordination --single-branch https://github.com/zhaw-iwi/prometheus.git
cd prometheus
git status --short --branch
git rev-parse HEAD
```

1. Read the [engineering guide](../../../.agents/CODEX.md), [project context](../../../.agents/CONTEXT.MD) and the opening of [PROJECT.md](../../../PROJECT.md) through **Current milestone state**. Stop before **Historical milestones checklist**. Use the [reference map](REFERENCES.md) for related work, the [instrument and coding guide](INSTRUMENTS.md) for constructs, and the [frozen v7 items](../../../src/main/resources/hri-study/materials-v7.json) for wording. The study software's [implementation roadmap](PLAN.md) has already served a different purpose.
2. Git supplies the [archive instructions](../../../.data/experiment_02_12/README.md), [verification manifest](../../../.data/experiment_02_12/verification.json), source and aggregate accounts. To rerun participant-level analyses, obtain **`cohort-analysis.zip` and its matching `cohort-analysis.key`** from the study owner via the approved restricted storage and separate key channel. On the original Windows device the ZIP is under `.data/experiment_02_12/` and the key is under `%LOCALAPPDATA%\Prometheus\ArchiveKeys\experiment_02_12\`. On another device use any authorized paths. The separate database recovery backup, live service, operator credentials and paid provider are unnecessary.
3. Check that the research ZIP is **4,442,510 bytes** with SHA-256 **`c10a13ac8ff38ec20e48c007db06955452d62a7febfbe120f913b0b43d6de0b1`**. It uses WinZip AES-256. Read members in memory with an AES-capable reader. If extraction is needed, use an access-restricted directory outside the checkout. Keep keys, raw exports, text, row-level joins, coding worksheets, executed private notebooks and identifying trace references there. Put only reviewed aggregates, code, blank templates and invented fixtures in the paper workspace. Honor participant deletion or exclusion instructions for derived copies.
4. With GitHub access alone, implement and run the synthetic notebook path and draft the motivation, design, methods and figure. If access or permission to report human evidence is unresolved, complete a design-led draft with a clearly labeled synthetic example. Keep a short internal list of missing inputs and empirical claims awaiting verification. Never present a fixture run or a value copied from this plan as an independent reproduction.

## M1 · Freeze the scope and reporting decisions

Write a short methods and decisions note in `paper/methods-notes.md`, relative to this file. Record the checkout revision, collection build `f57c1564d3f5cb2bcee02626639ee39e083c51e4`, export build `bc3e6e0e723058f0b7cee1da589c8115ab644cfe`, condition, recruitment context, populations and eligibility rules. All manuscript and notebook paths below are relative to this directory unless marked otherwise.

- Reconstruct the two classroom windows by **consent time** on 2 December 2026 in Europe/Zurich. KK1 is 14:15 inclusive to 14:26 exclusive. KK2 is 16:02 inclusive to 16:09 exclusive. Analyze them together descriptively and show the two original counts. One consent at 14:58 is a separate sensitivity case. Keep the 16 unused invitations in recruitment accounting. Wave labels were inferred retrospectively.
- Distinguish invitations, in-window consent, withdrawal, initial acceptance, execution of the initial task, assigned revision accepted and questionnaire submission. Count people once per endpoint. Keep unsuccessful sessions. Record the inclusion policy for previously saved records of the withdrawn student. Flow accounting can show the withdrawal. For substantive analyses use the permitted population and label it on every table. Report the non-withdrawn sensitivity alongside inclusive benchmarks where applicable.
- Ask the study owner for the actual institutional review, exemption or locally applicable basis, classroom consent and voluntariness arrangements, eligibility/age information, publication scope and withdrawal/deletion handling. The participant sheet and owner-requested release document what the system offered. Only the authors can supply missing institutional facts. Describe demographics actually collected. Keep drafting independent sections while these answers are pending. [Participant information](review/v0.1/PARTICIPANT.md) · [Runbook](RUNBOOK.md) · [HRI human-participant guidance](https://humanrobotinteraction.org/2027/studies-with-human-participants/)

**Pass when** the note identifies each analysis population, the permitted use or outstanding owner decision, and the empirical or design-led draft path. A reader can tell which version students used and which conclusions need new participants.

## M2 · Build a portable notebook workflow and reproduce cohort flow

Create `analysis/01_cohort.ipynb`, a small loader/runner in `analysis/`, a pinned Python dependency file, and a miniature invented fixture. Use Jupyter notebooks with a Markdown question, named input tables, executable transformations, assertions and a final aggregate table. The runner must execute each notebook in its own fresh kernel, in order, and exit nonzero on a failed assertion. Choose one supported Python minor version (target 3.12), document it and pin the tested environment. Python, an IPython kernel, nbclient/nbformat and pyzipper suffice for the execution and AES portions. The collection needs no model inference.

M2 delivers the following command interface. Run from the repository root in an activated virtual environment (`python -m venv .venv`). Use the active environment's kernel. Identify the repo root from the runner's location so another device needs no path edits.

```sh
python -m pip install -r .doc/papers/hri/analysis/requirements.txt
python .doc/papers/hri/analysis/run.py --mode synthetic
python .doc/papers/hri/analysis/run.py --mode cohort
```

For cohort mode, read file paths from `HRI_COHORT_ZIP` and `HRI_COHORT_KEY_FILE` and an owner-restricted output directory from `HRI_PAPER_WORKDIR`. Set these as shell environment variables (`$env:NAME = 'path'` in PowerShell or `export NAME='/path'` in a POSIX shell). Read the key inside Python. Emit aggregate outputs to a clearly mode-labeled directory. Keep source notebooks output-free and never print example participant rows or private text to notebook cells. A missing file, wrong archive or bad key should identify the dependency without exposing the secret or silently switching modes.

Read the ZIP's `analysis/data-dictionary.md`. Reproduce `analysis/wave-summary.json` from `exports/cohort.json` using the bundled `analysis/replay.py` as an independent check. Derive the analysis flow from `tables/attempt-index.csv` and compare by wave. Join other tables on `attemptId`, count distinct `participantId`, and check join cardinality. The archive covers 50 attempts, 50 participant IDs, 9,193 journal records, 4,127 receipts, 196 forms, 623 answer items, and 27 acceptance snapshots. The original assessment CSV has 639 **data** rows including 16 placeholders.

**Pass when** synthetic mode runs from a fresh clone, and its invented cases distinguish a repeated acceptance, a skipped or inapplicable item and an incorrect sign mapping. In cohort mode, hash verification passes, archived replay agrees for all four groups, and the independent flow returns **20 KK1, 13 KK2, 1 between windows, 16 without consent**. Of the 33 in-window consents, 32 submitted the post form and one withdrew. Report any discrepancy against source records before carrying the number into the draft.

## M3 · Trace accepted terms through execution and revision

Create `analysis/02_agreements_execution.ipynb` and a task-by-endpoint table. Read `agreements.jsonl`, `operations.jsonl`, `receipts.jsonl` and `journal.jsonl` under the archive's `tables/` directory. The verbatim export is the tie-breaker. Count initial acceptance from the first immutable snapshot per attempt. Classify the assigned revision by comparing successive accepted activity terms and their run context. A second guessing game starting at the same budget is a restart. A revision request or assistant acknowledgment alone supplies no evidence of an accepted change. Later exporter fields can cross-check the reconstruction.

For each committed `SIGN_ANSWER`, join its parent TURN using attempt and `recordId`, and its committed receipt using attempt and `requestId`. Link the accepted snapshot by active run and revision. Decode the receipt's JSON `input`, align its recognized sign and observation identity to the newly recorded answer in `coordination.signAnswers.answers`, then compare the answer with the accepted `activity.yesSign` / `noSign`. Count distinct pending questions per attempt. The saved answer list accumulates across turns. Count each new answer once, and exclude demonstrations and waits. For guessing, count a confirmed guess from committed outcome evidence. State the separate meaning of each task's execution endpoint.

| Check against the unmodified archive | Guessing | Hand signs |
|---|---:|---:|
| Consented in the windows | 17 | 16 |
| Initial agreement, including the subsequently withdrawn session | 15 | 10 |
| Initial agreement among non-withdrawn students | 14 of 16 | 10 of 16 |
| Observed execution | 8 students confirmed at least one correct guess | 10 of 10 starters answered all 3 questions |
| Assigned revision accepted | 0 of 15 starters | 0 of 10 starters |

**Pass when** the 30 committed sign answers resolve to 30 distinct attempt/question pairs and their mapping fidelity can be recomputed from recognized input through saved answer. Initial inspection found 30 matches. The two extra guessing snapshots both repeat a limit of 15. A deliberately reversed answer in the invented fixture must be detected. Explain that the sign data establish what the executor did with recognized inputs. The study recorded no raw video or audio for checking the physical gestures. [Camera evidence](CAMERA.md)

## M4 · Reproduce questionnaire results and their denominators

Create `analysis/03_questionnaires.ipynb`. Use `tables/answers.jsonl`, the v7 manifest in `reference/at-collection/`, and the M2/M3 population and acceptance definitions. Restrict the primary questionnaire table to the 32 in-window, non-withdrawn post respondents. Preserve numeric, skipped, inapplicable and unsubmitted counts separately. Export the 1–7 distribution for every rating, with a median over numeric responses. Keep the original wording and direction of effort. The pre-items measure background, so do not calculate a pre/post gain. V9 satisfaction, compliance and map exposure were never administered here.

| V7 post item | Numeric n | Expected median |
|---|---:|---:|
| `post.umux.capabilities` | 32 | 4 |
| `post.umux.ease` | 32 | 4 |
| `post.clarity` | 32 | 5 |
| `post.correction` | 26 | 4 |
| `post.control` | 25 | 5 |
| `post.effort` | 30 | 4 |

Calculate each complete pair's raw UMUX-LITE as `(capabilities + ease - 2) * 100 / 12`, then average across respondents. Cross-check against `umux_lite_raw_0_100` in `exports/assessments.csv` once per attempt. Keep the four exploratory coordination items separate. Show the full control-rating distribution before discussing the descriptive 5–7 group. Link that group to acceptance and assigned revision by attempt. For background, compute English comfort and describe the three free-text familiarity prompts. Use a written rubric and human review for any numerical claim about free-text familiarity. [Instrument rationale](INSTRUMENTS.md)

**Pass when** raw UMUX-LITE averages **53.90625/100** across 32 complete pairs and English comfort has median **6/7**. Of 24 non-withdrawn respondents with an initial acceptance, 19 gave a numeric control rating, 13 of them selected 5–7, and none accepted the assigned revision. Five answered inapplicable or skipped. Eight of the 32 respondents selected a technical finish. The draft must preserve the distinction between broadly perceived control and the one assigned in-task change.

## M5 · Check understanding and reconstruct one example

Create `analysis/04_understanding.ipynb`, a blank coding sheet, and one anonymized, paraphrased trace suitable for a figure if verified. The ten eligible sign starters all completed three questions. Pair each locked `signs.mapping` answer with the saved mapping in force when the person answered. The task card and terms remained accessible at this assessment. Keep the private prediction, the answer about current mapping and the separate answer about what changed distinct.

Give two human readers the same ten records, a codebook and separate restricted worksheets. Define **matches both**, **reverses both**, **partial or unclear**, and **missing**. Record disagreements and adjudication with a rationale. Keep the earlier first-pass tally out of the coder packet. It was 7 matching, 2 reversed and 1 partial. Treat that as provisional. The adjudicated result may differ. Python validates eligibility, one judgment per coder per item, unresolved cases and aggregate totals. Read a restricted CSV at the optional path `HRI_CODING_FILE`, with columns `attemptId,item,coder1,coder2,adjudicated`. Keep rationales and source references in the private worksheets. Record a checksum of the label file in the restricted run manifest. Without it, emit a pending-coding status and run all quantitative analyses. Exercise the full coding path with invented labels in synthetic mode.

For the illustrative episode, look for the sign session in which a swap was discussed after the last answer. Order the accepted terms, committed question answers, participant's change request, assistant reply, subsequent acceptance history and understanding response. Check available display evidence and identify any gap. Keep source event references restricted. Paraphrase only what the trace supports. The evidence cannot establish why a student acted or what they saw off-screen. Technical endings across the two tasks give a separate reason to discuss interface friction.

**Pass when** the notebook reproduces counts from the adjudicated sheet and a reader can verify the vignette against its ordered private evidence. If the human judgments or trace review are pending, have the notebook report that status explicitly and finish the draft using verified structural findings. Omit any unverified individual account. The subset and any incomplete coding must remain visible. [Coding rules](INSTRUMENTS.md) · [Previous trace observations](../../../.agents/COORDINATION_UPDATE_RESULTS.md)

## M6 · Write, build and hand over the first draft

Deliver `paper/main.tex`, `paper/references.bib`, the figure and results table used by the text, a compiled PDF, and concise build/rerun instructions. Target four pages of main text. Use ACM `sigconf`, US letter, two columns, 2–4 pages excluding references, with no appendices. The LBR deadline is **8 December 2026, 23:59 Anywhere on Earth**, equivalent to **9 December at 12:59 in Zurich**. Recheck the call if the venue or date changes. Submission is a later author decision. [Official LBR call](https://humanrobotinteraction.org/2027/late-breaking-reports/)

| Space | What the reader should learn |
|---|---|
| Page 1 | Open with the change in sign meaning. Position the problem in grounding and joint activity. State the design contribution and focused descriptive question. |
| Page 2 | Explain proposal, acceptance, active agreement and authorized execution with one compact figure. Describe the actual classroom procedure, recruitment, embodiment, evidence sources and inclusion decisions. |
| Page 3 | Present one compact table covering both tasks and their denominators. Use the sign results to connect execution to understanding. Use usability and perceived control to interpret the interaction. |
| Page 4 | Show what the verified episode teaches about making a revision available and legible. Discuss technical endings, measurement limits, single condition and later redesign. State the next evaluation question. |

Use the [literature map](REFERENCES.md) to check primary sources for each claim. Clark and Brennan or Klein et al. ground the coordination problem. Chai et al. motivate measuring actual and perceived common ground separately. IrisTK and PROMISE position the state-machine and orchestration lineage. Lewis et al. support the usability instrument. Verify bibliography metadata and read the passages cited. Explain any generative AI used in system implementation, research or analysis in the methods as required by the call.

**Draft acceptance checks**

- Run the notebook suite twice from clean kernels and empty output directories using the same frozen inputs. Compare the analytical contents of aggregate JSON/CSV outputs, ignoring run timestamps and machine paths. Record Python/dependency versions, checkout and archive hashes, run mode and coding status. The GitHub-only path must also pass on the invented fixture. Record which checks actually ran.
- Map every empirical number, denominator and caption to a notebook output. Check agreement with the independent archive replay and resolve differences from earlier counts. If inclusion decisions change the population, recompute all dependent tables. For a design-led draft, label the example synthetic throughout and remove classroom findings from its abstract, figure and conclusions.
- Build from the `paper/` directory with `latexmk -pdf -halt-on-error main.tex` using a TeX distribution with `acmart`. Inspect the PDF page by page for page count, figure labels, table readability, citations and anonymization. Check metadata, institutional branding, acknowledgments and identifying URLs. Include the documented anonymized ethics/consent statement for a human-results submission. Mark outstanding author decisions in the internal handoff.
- Hand the owner the source, PDF, commands, aggregate evidence, verified claims and remaining limitations. Stop for review. On the December timetable, prioritize M1–M4 and a readable M6 draft. M5 adds interpretive depth when independent review is available.
