/*
 * ============================================================
 *  SESSION 3 — Bit Manipulation & Optimization
 *  File: s3_bit_hacks.c
 *
 *  Concept Goal
 *  ────────────
 *  Replace slow branching/loop logic with O(1) bitwise tricks
 *  used in competitive coding, embedded systems, and OS kernels.
 *
 *  3-Stage Progression
 *  ───────────────────
 *  STAGE 1  Read & run all provided implementations
 *  STAGE 2  Implement the TODOs using ONLY bitwise ops
 *  STAGE 3  Visualise each bit trick with a binary display
 *
 *  Compile
 *  ───────
 *  gcc -Wall -o s3bh s3_bit_hacks.c && ./s3bh
 * ============================================================
 */

#include <stdio.h>
#include <stdint.h>

/* ─────────────────────────────────────────
 *  Utility: print a number in binary
 * ───────────────────────────────────────── */
void print_binary(const char *label, unsigned int n)
{
    printf("%-28s = ", label);
    for (int i = 31; i >= 0; i--)
    {
        printf("%d", (n >> i) & 1);
        if (i % 4 == 0 && i > 0) printf(" "); /* group into nibbles */
    }
    printf("  (%u)\n", n);
}

/* ════════════════════════════════════════
 *  STAGE 1 — Provided Examples (run as-is)
 *
 *  Trick                       Formula
 *  ─────────────────────────────────────────────
 *  Is power of two?            n > 0 && (n & (n-1)) == 0
 *  Swap two ints (no temp)     a^=b; b^=a; a^=b;
 *  Get lowest set bit          n & (-n)
 *  Turn off lowest set bit     n & (n-1)
 *
 *  Expected output (Stage 1):
 *  is_power_of_two(8)  = 1
 *  is_power_of_two(6)  = 0
 *  After XOR swap: a=20 b=10
 *  lowest_set_bit(12)  = 4   (binary: ...0100)
 * ════════════════════════════════════════ */

int is_power_of_two(unsigned int n)
{
    return n > 0 && (n & (n - 1)) == 0;
}

void xor_swap(int *a, int *b)
{
    /* Works because x^x = 0 and x^0 = x */
    *a ^= *b;
    *b ^= *a;
    *a ^= *b;
}

unsigned int lowest_set_bit(unsigned int n)
{
    return n & (unsigned int)(-(int)n);
}

void stage1_demo(void)
{
    printf("is_power_of_two(8)  = %d\n", is_power_of_two(8));
    printf("is_power_of_two(6)  = %d\n", is_power_of_two(6));

    int a = 10, b = 20;
    xor_swap(&a, &b);
    printf("After XOR swap: a=%d b=%d\n", a, b);

    unsigned int val = 12; /* binary: ...1100 */
    printf("lowest_set_bit(12)  = %u\n", lowest_set_bit(val));
}

/* ════════════════════════════════════════
 *  STAGE 2 — Implement with Bitwise Only
 *
 *  Fill each TODO using ONLY &, |, ^, ~, <<, >>.
 *  No multiplication, division, or if-statements.
 *
 *  Expected output (Stage 2):
 *
 *  count_set_bits(255)    = 8
 *  count_set_bits(7)      = 3
 *  is_even(10)            = 1
 *  is_even(7)             = 0
 *  abs_without_branch(-5) = 5
 *  abs_without_branch(3)  = 3
 *  toggle_nth_bit(5, 1)   = 7   (101 XOR 010 = 111)
 * ════════════════════════════════════════ */

/* Count number of 1-bits (Brian Kernighan's algorithm) */
int count_set_bits(unsigned int n)
{
    int count = 0;
    /* TODO ← while n != 0: n = n & (n-1), count++   */
    /* Hint: n & (n-1) clears the LOWEST set bit       */
    (void)n;
    return count;
}

/* 1 if even, 0 if odd — without using % or / */
int is_even(int n)
{
    /* TODO ← even numbers have bit-0 = 0               */
    (void)n;
    return -1; /* replace */
}

/* Absolute value without a branch */
int abs_without_branch(int n)
{
    /* Trick: arithmetic right-shift fills with sign bit
       mask = n >> 31  →  0x00000000 (positive) or 0xFFFFFFFF (negative)
       (n + mask) ^ mask  gives abs(n)                                    */
    /* TODO ← implement using the mask trick            */
    (void)n;
    return -1; /* replace */
}

/* Toggle (flip) the n-th bit (0-indexed from LSB) */
unsigned int toggle_nth_bit(unsigned int value, int n)
{
    /* TODO ← use XOR with a mask that has only bit n set */
    (void)n;
    return value; /* replace */
}

void stage2_demo(void)
{
    printf("count_set_bits(255)    = %d  (expect 8)\n", count_set_bits(255));
    printf("count_set_bits(7)      = %d  (expect 3)\n", count_set_bits(7));
    printf("is_even(10)            = %d  (expect 1)\n", is_even(10));
    printf("is_even(7)             = %d  (expect 0)\n", is_even(7));
    printf("abs_without_branch(-5) = %d  (expect 5)\n", abs_without_branch(-5));
    printf("abs_without_branch(3)  = %d  (expect 3)\n", abs_without_branch(3));
    printf("toggle_nth_bit(5, 1)   = %u  (expect 7)\n", toggle_nth_bit(5, 1));
}

/* ════════════════════════════════════════
 *  STAGE 3 — Visual Binary Trace
 *
 *  Show HOW each trick works, bit by bit.
 *  Uncomment the STAGE 3 block below.
 *
 *  Expected output (Stage 3):
 *
 *  ── Brian Kernighan step-by-step for n=12 ──
 *  n before             = 0000 0000 0000 0000 0000 0000 0000 1100  (12)
 *  n & (n-1) → step 1  = 0000 0000 0000 0000 0000 0000 0000 1000  (8)
 *  n & (n-1) → step 2  = 0000 0000 0000 0000 0000 0000 0000 0000  (0)
 *  Total set bits = 2
 * ════════════════════════════════════════ */

void stage3_visual_trace(void)
{
/* ── STAGE 3: uncomment below ─────────────────────── */
/*
    unsigned int n = 12;
    printf("── Brian Kernighan step-by-step for n=%u ──\n", n);
    print_binary("n before", n);
    int count = 0;
    while (n)
    {
        n = n & (n - 1);
        count++;
        char label[40];
        sprintf(label, "n & (n-1) → step %d", count);
        print_binary(label, n);
    }
    printf("Total set bits = %d\n", count);

    printf("\n── XOR Swap visual ──\n");
    unsigned int x = 0b1010, y = 0b1100;
    print_binary("x before", x);
    print_binary("y before", y);
    x ^= y; print_binary("x ^= y", x);
    y ^= x; print_binary("y ^= x", y);
    x ^= y; print_binary("x ^= y", x);
    printf("x=%u y=%u (swapped)\n", x, y);
*/
    printf("(Uncomment Stage 3 block)\n");
}

/* ════════════════════════════════════════
 *  MAIN
 * ════════════════════════════════════════ */
int main(void)
{
    printf("=== STAGE 1: Provided Bit Tricks ===\n");
    stage1_demo();

    printf("\n=== STAGE 2: Implement the TODOs ===\n");
    stage2_demo();

    printf("\n=== STAGE 3: Visual Binary Trace ===\n");
    stage3_visual_trace();

    return 0;
}
