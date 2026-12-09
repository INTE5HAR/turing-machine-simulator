<p align="center">
  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:0d1117,100:f0b429&height=160&section=header&text=Turing%20Machine%20Simulator&fontSize=40&fontColor=ffffff" alt="Turing Machine Simulator banner" />
</p>

<p align="center">
  <img src="https://readme-typing-svg.demolab.com?font=Fira+Code&size=20&duration=3000&pause=1000&color=F0B429&center=true&vCenter=true&width=700&lines=Define+states+and+transition+rules;Load+a+tape+and+step+through+the+computation;Unary+increment:+111+%E2%86%92+1111" alt="Typing animation" />
</p>

A [Turing machine](https://en.wikipedia.org/wiki/Turing_machine) is an abstract model of computation. It uses a tape, a read/write head, a set of states and transition rules. This project implements a deterministic, single-tape Turing machine in Java. It implements the basic operations of the model: read, write, move, change state and halt.

The project has three parts:

- **Engine** (`TuringMachine`): the simulator itself, with no dependency on any user interface.
- **Program parser** (`ProgramParser`): builds a machine from a short text description.
- **Graphical front end** (`TuringMachineApp`): a Swing window to load a program, run it step by step and watch the tape, the head and the rule that applies.

![Graphical front end after three steps of the "Flip every bit" program](docs/screenshot.png)

## Features

### Engine

- Sparse tape with a configurable blank symbol
- Transition rules keyed by state and read symbol
- Transition completeness validation (`isComplete`, `validateCompleteness`, `getMissingTransitions`)
- Halt states, a fallback halt state for missing rules (`setFallbackHaltState`), and status tracking (`TerminationReason`, `isHalted`, `isStuck`)
- Two tape modes: doubly infinite, or semi-infinite with a left end at cell 0 (`TapeMode.SEMI_INFINITE`)
- Tape inspection: arbitrary ranges, snapshots that include the head, snapshots with a head marker, and coordinate offsets
- Single-step execution (`step`) and bounded execution (`run(maxSteps)`)
- Direct control operations: `loadTape`, `readSymbol`, `writeSymbol`, `moveLeft`, `moveRight`, `stay`, `addTransition`, `addHaltState`
- Read-only rule lookup (`getRule`) to show which rule applies before a step runs

### Program format and parser

- One rule per line, in plain text
- Optional `start:`, `blank:` and `halt:` lines
- Error messages that name the line with the problem (for example a duplicate rule or an unknown direction)

### Graphical front end

- Tape view with cell numbers and a head marker
- Controls: Step, Back, Run/Pause, Reset, and a speed slider
- Rulebook table that selects the rule the machine uses next
- History table of all steps run so far
- Program editor with a choice of tape mode
- Text that describes the next step and the last step
- Five built-in example programs
- A run pauses after 10,000 steps, because a machine can run forever

## Requirements

- Java 8 or later (the code compiles with `--release 8`)
- `javac` and `java` on your `PATH`
- A desktop environment to open the graphical front end (the engine and the tests run without one)

## Project structure

```text
.
├── docs/
│   └── screenshot.png
├── src/
│   ├── main/java/com/inte5har/tm/
│   │   ├── Main.java                  # Command-line example
│   │   ├── ProgramParser.java         # Text program -> TuringMachine
│   │   ├── TuringMachine.java         # Core simulator
│   │   └── ui/
│   │       ├── Explainer.java         # Text description of each step
│   │       ├── Presets.java           # Built-in example programs
│   │       ├── SimulationSession.java # One run, with step history and rewind
│   │       ├── TapePanel.java         # Draws the tape and head
│   │       └── TuringMachineApp.java  # Main window
│   └── test/java/com/inte5har/tm/
│       ├── TuringMachineTest.java     # Engine tests
│       └── ui/
│           └── SimulationSessionTest.java  # Parser, session and example tests
├── LICENSE
└── README.md
```

## Quick start

Run these commands from the repository root.

Compile (Git Bash, macOS or Linux):

```bash
javac -d out $(find src/main -name '*.java')
```

Compile (PowerShell):

```powershell
javac -d out (Get-ChildItem -Recurse src/main -Filter *.java).FullName
```

Open the graphical front end:

```bash
java -cp out com.inte5har.tm.ui.TuringMachineApp
```

Run the command-line example:

```bash
java -cp out com.inte5har.tm.Main
```

Expected output:

```text
Initial intent: unary increment
Steps executed: 4
Final state: halt
Head position: 3
Tape: 1111
```

> **Note:** The `*.java` wildcard does not expand in Windows Command Prompt. Use PowerShell, Git Bash, or an IDE such as VS Code.

## Using the graphical front end

1. Pick a program in the **Example** list. The program and the starting tape load automatically.
2. Press **Step** to run one rule. Press **Run** to run steps automatically, and use the slider to set the speed.
3. Press **Back** to undo the last step. Press **Reset** to return to the start of the tape.
4. Edit the text in **Tape contents** and press Enter to start with a different tape. Leave it empty for a blank tape.
5. Use the tabs on the right:
   - **Rulebook** lists all rules. The selected row is the rule for the next step.
   - **Edit program** holds the program text. Press **Apply program** to load your changes.
   - **History** lists every step run so far.
   - **How it works** gives a short description of the model.

A run ends in one of three conditions:

| Condition | Meaning |
|-----------|---------|
| Halted | The machine entered a halt state. |
| Stuck | No rule exists for the current state and symbol. |
| Paused at 10,000 steps | The machine did not stop within the step limit. |

## Program format

A program is plain text with one rule on each line:

```text
start: q0
blank: _
halt: halt

q0 1 -> q0 1 R
q0 _ -> halt 1 S
```

| Line | Meaning |
|------|---------|
| `start: q0` | Start state. Optional. The default is the state of the first rule. |
| `blank: _` | Blank symbol. Optional. The default is `_`. |
| `halt: h1 h2` | One or more halt states, separated by spaces. Required. |
| `state read -> next write move` | A rule. In `state`, reading `read`: write `write`, move the head, and go to `next`. |

- `move` is `L` (left), `R` (right) or `S` (stay).
- Each symbol is one character. The character `#` starts a comment and cannot be used as a symbol.
- The parser rejects these errors: a malformed line, a symbol longer than one character, an unknown direction, a duplicate rule for the same state and symbol, a missing halt state, and a start state that is also a halt state.

## Built-in examples

| Program | Input | Result | Steps |
|---------|-------|--------|-------|
| Flip every bit | `10110` | `01001` | 6 |
| Add one (tally marks) | `111` | `1111` | 4 |
| Add one (binary) | `1011` | `1100` | 8 |
| Palindrome (a/b) | `abba` | halts in `accept` | 15 |
| Busy Beaver (3 states) | blank tape | five `1`s, halts in `H` | 21 |

Steps include the last rule that enters the halt state.

### Example: unary increment

The machine adds one `1` to a unary number.

| State | Read | Next state | Write | Move  |
|-------|------|------------|-------|-------|
| `q0`  | `1`  | `q0`       | `1`   | Right |
| `q0`  | `_`  | `halt`     | `1`   | Stay  |

1. The head reads `1` and moves right. This repeats until the head reads a blank.
2. The head reads a blank, writes `1`, and enters `halt`.

Input `111` becomes `1111`.

## Run the tests

The tests use plain Java assertions and have no external dependency. Run them from the repository root.

```bash
javac -d out $(find src -name '*.java')
java -cp out com.inte5har.tm.TuringMachineTest
java -cp out com.inte5har.tm.ui.SimulationSessionTest
```

PowerShell:

```powershell
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp out com.inte5har.tm.TuringMachineTest
java -cp out com.inte5har.tm.ui.SimulationSessionTest
```

Expected output:

```text
All tests passed
All session tests passed.
```

## Use the engine in your own code

```java
TuringMachine machine = new TuringMachine("q0", '_');
machine.addHaltState("halt");
machine.addTransition("q0", '1', "q0", '1', TuringMachine.Direction.RIGHT);
machine.addTransition("q0", '_', "halt", '1', TuringMachine.Direction.STAY);

machine.loadTape("111");
int steps = machine.run(100);

System.out.println(machine.getTapeSnapshot()); // 1111
```

To build a machine from text, use the parser:

```java
ProgramParser.Program program = ProgramParser.parse(text);
TuringMachine machine = program.build(TuringMachine.TapeMode.DOUBLY_INFINITE);
machine.loadTape("111");
machine.run(100);
```

`ProgramParser.parse` throws `ProgramParser.ParseException` for a wrong program. The exception message names the line.

## Handling limitations

The engine has options for common constraints of Turing machines.

### Missing transition rules and halting

- **Completeness check:** Use `machine.isComplete()` or `machine.validateCompleteness()` to check that every state and symbol pair has a rule. Call `machine.getMissingTransitions()` to list the missing pairs.
- **Fallback halt state:** By default, the machine stops when no rule matches. To enter a halt state instead, call `machine.setFallbackHaltState("reject")`. The machine then enters that state, `isHalted()` returns `true`, and `getTerminationReason()` returns `TerminationReason.HALTED`.
- **Termination reason:** `machine.getTerminationReason()` returns `HALTED`, `MISSING_TRANSITION` or `STEP_LIMIT_REACHED`. `machine.isStuck()` tells you if a rule was missing.
- **Strict mode:** `machine.setStrictTransitions(true)` makes the machine throw an `IllegalStateException` when it finds a missing rule.

### Tape boundaries and snapshots

- **Tape modes:** The default tape is doubly infinite (`TapeMode.DOUBLY_INFINITE`) and allows negative head positions. For a semi-infinite tape, call `machine.setTapeMode(TapeMode.SEMI_INFINITE)`. The head then cannot move left of cell 0.
- **Snapshot with head:** `machine.getTapeSnapshot(true)` extends the range to include the head, even over blank cells.
- **Snapshot with head marker:** `machine.getTapeSnapshotWithHead()` puts the symbol under the head in brackets, for example `111[1]`.
- **Range snapshot:** `machine.getTapeSnapshot(fromPosition, toPosition)` returns the cells between two positions.
- **Position limits:** `machine.getMinPosition()`, `machine.getMaxPosition()` and `machine.getTapeOffset()` give the limits of the written cells.

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE).
