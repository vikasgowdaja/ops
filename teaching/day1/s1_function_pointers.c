/*
 * ============================================================
 *  SESSION 1 — Function Pointers: Callbacks & State Machines
 *  File: s1_function_pointers.c
 *
 *  Concept Goal
 *  ────────────
 *  A function pointer stores the ADDRESS of a function the
 *  same way a data pointer stores the address of a variable.
 *  This lets you:
 *    • pass behaviour as an argument (callback pattern)
 *    • build a dispatch table (jump table / state machine)
 *
 *  3-Stage Progression
 *  ───────────────────
 *  STAGE 1  Understand syntax — read & run the scaffold
 *  STAGE 2  Implement the callback sorter (fill TODOs)
 *  STAGE 3  Build the state machine (uncomment section)
 *
 *  Compile
 *  ───────
 *  gcc -Wall -o s1fp s1_function_pointers.c && ./s1fp
 * ============================================================
 */

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

/* ════════════════════════════════════════
 *  STAGE 1 — Syntax Crash Course
 *
 *  Read this block carefully before Stage 2.
 *
 *  Syntax:
 *    return_type (*pointer_name)(param_types);
 *
 *  Example:
 *    int (*op)(int, int);   // pointer to a function
 *                           // that takes 2 ints, returns int
 *
 *  Expected output (Stage 1):
 *    add(3,4)      = 7
 *    subtract(3,4) = -1
 *    multiply(3,4) = 12
 * ════════════════════════════════════════ */

int add     (int a, int b) { return a + b; }
int subtract(int a, int b) { return a - b; }
int multiply(int a, int b) { return a * b; }

void stage1_syntax_demo(void)
{
    /* Declare a function pointer                     */
    int (*operation)(int, int);

    /* Assign — just use the function name (no &)    */
    operation = add;
    printf("add(3,4)      = %d\n", operation(3, 4));

    operation = subtract;
    printf("subtract(3,4) = %d\n", operation(3, 4));

    operation = multiply;
    printf("multiply(3,4) = %d\n", operation(3, 4));
}

/* ════════════════════════════════════════
 *  STAGE 2 — Callback Pattern
 *
 *  Implement a generic sort that accepts a comparator
 *  callback (like the real qsort from stdlib).
 *
 *  Fill every TODO ← YOU WRITE THIS block.
 *
 *  Expected output (Stage 2):
 *
 *  ── Ascending sort ──
 *  1 3 5 7 9
 *  ── Descending sort ──
 *  9 7 5 3 1
 * ════════════════════════════════════════ */

/* Comparator type: returns negative / 0 / positive */
typedef int (*Comparator)(int, int);

/* TODO ← Write ascending comparator                */
/* int cmp_asc(int a, int b) { ... }                */

/* TODO ← Write descending comparator               */
/* int cmp_desc(int a, int b) { ... }               */

/* Bubble sort — accepts ANY comparator             */
void bubble_sort(int *arr, int n, Comparator cmp)
{
    /* TODO ← implement bubble sort using cmp(a,b)  */
    /* Swap when cmp(arr[j], arr[j+1]) > 0          */
    (void)arr; (void)n; (void)cmp; /* remove when done */
}

void print_array(const char *label, int *arr, int n)
{
    printf("── %s ──\n", label);
    for (int i = 0; i < n; i++)
        printf("%d ", arr[i]);
    printf("\n");
}

void stage2_callback_demo(void)
{
    int data[] = {5, 3, 9, 1, 7};
    int n = 5;

    /* TODO ← call bubble_sort with cmp_asc, then print  */
    /* TODO ← call bubble_sort with cmp_desc, then print */

    (void)data; (void)n; /* remove when done */
    printf("(Stage 2 TODOs not filled yet)\n");
}

/* ════════════════════════════════════════
 *  STAGE 3 — State Machine via Jump Table
 *
 *  A vending machine has 4 states.
 *  We store handler functions in an array indexed by state.
 *  Transitioning = changing the state index.
 *
 *  Expected output (Stage 3):
 *
 *  [IDLE]     Waiting for coin...
 *  [HAS_COIN] Coin inserted. Press select.
 *  [DISPENSING] Dispensing item...
 *  [IDLE]     Waiting for coin...
 *
 *  Uncomment the STAGE 3 block to activate.
 * ════════════════════════════════════════ */

/* ── STAGE 3: uncomment below ─────────────────────── */
/*
typedef enum { IDLE, HAS_COIN, DISPENSING, NUM_STATES } State;

typedef State (*StateHandler)(void);

State handle_idle(void)
{
    printf("[IDLE]       Waiting for coin...\n");
    return HAS_COIN;
}

State handle_has_coin(void)
{
    printf("[HAS_COIN]   Coin inserted. Press select.\n");
    return DISPENSING;
}

State handle_dispensing(void)
{
    printf("[DISPENSING] Dispensing item...\n");
    return IDLE;
}

void stage3_state_machine(void)
{
    // Jump table: index = current state → handler function
    StateHandler table[NUM_STATES] = {
        handle_idle,
        handle_has_coin,
        handle_dispensing
    };

    State current = IDLE;
    for (int step = 0; step < 4; step++)
        current = table[current]();  // call handler, get next state
}
*/

int main(void)
{
    printf("=== STAGE 1: Function Pointer Syntax ===\n");
    stage1_syntax_demo();

    printf("\n=== STAGE 2: Callback — Generic Sort ===\n");
    stage2_callback_demo();

    printf("\n=== STAGE 3: State Machine (Jump Table) ===\n");
    /* TODO ← call stage3_state_machine() after uncommenting */
    printf("(Uncomment STAGE 3 block and call stage3_state_machine)\n");

    return 0;
}
