/*
 * ============================================================
 *  SESSION 3 — Structure Padding & Cache Performance
 *  File: s3_struct_alignment.c
 *
 *  Concept Goal
 *  ────────────
 *  The CPU reads memory in ALIGNED chunks (4 or 8 bytes).
 *  If a struct field is misaligned the compiler inserts
 *  "padding" bytes — wasting memory AND cache lines.
 *  Re-ordering fields from LARGEST → SMALLEST eliminates
 *  most padding.
 *
 *  3-Stage Progression
 *  ───────────────────
 *  STAGE 1  Observe compiler-inserted padding with sizeof()
 *  STAGE 2  Manually draw the layout; predict the sizes
 *  STAGE 3  Packed struct vs aligned struct — measure
 *
 *  Compile
 *  ───────
 *  gcc -Wall -o s3sa s3_struct_alignment.c && ./s3sa
 * ============================================================
 */

#include <stdio.h>
#include <stddef.h>   /* offsetof() */
#include <stdint.h>

/* ════════════════════════════════════════
 *  STAGE 1 — Observe Padding
 *
 *  Run as-is.  Predict the sizes BEFORE running.
 *
 *  Layout of Padded:
 *  ┌──────┬──────┬──────┬──────┬──────────┬──────────┐
 *  │ char │ PAD  │ PAD  │ PAD  │  int(4B) │double(8B)│
 *  └──────┴──────┴──────┴──────┴──────────┴──────────┘
 *    1 B    3 B pad         4 B              8 B
 *  Total = 16 bytes (not 13!)
 *
 *  Layout of Optimised (fields sorted large→small):
 *  ┌──────────┬──────────┬──────┐
 *  │double(8B)│  int(4B) │ char │  (+ 3 B tail pad for alignment)
 *  └──────────┴──────────┴──────┘
 *  Total = 16 bytes same BUT different field order
 *
 *  Expected output (Stage 1):
 *  sizeof(Padded)     = 16
 *  sizeof(Optimised)  = 16
 *  sizeof(Packed)     = 13  ← __attribute__((packed)) removes padding
 * ════════════════════════════════════════ */

/* BAD ordering: char forces 3 bytes of padding before int */
typedef struct {
    char   c;       /* 1 byte */
                    /* 3 bytes padding inserted by compiler */
    int    i;       /* 4 bytes */
    double d;       /* 8 bytes */
} Padded;

/* GOOD ordering: largest to smallest */
typedef struct {
    double d;       /* 8 bytes */
    int    i;       /* 4 bytes */
    char   c;       /* 1 byte  + 3 tail bytes for struct alignment */
} Optimised;

/* PACKED: force NO padding (may be slower on some CPUs) */
typedef struct __attribute__((packed)) {
    char   c;
    int    i;
    double d;
} Packed;

void stage1_demo(void)
{
    printf("sizeof(Padded)    = %zu  (expected 16)\n", sizeof(Padded));
    printf("sizeof(Optimised) = %zu  (expected 16)\n", sizeof(Optimised));
    printf("sizeof(Packed)    = %zu  (expected 13)\n", sizeof(Packed));

    printf("\nField offsets in Padded:\n");
    printf("  c @ offset %zu\n", offsetof(Padded, c));
    printf("  i @ offset %zu\n", offsetof(Padded, i));
    printf("  d @ offset %zu\n", offsetof(Padded, d));

    printf("\nField offsets in Optimised:\n");
    printf("  d @ offset %zu\n", offsetof(Optimised, d));
    printf("  i @ offset %zu\n", offsetof(Optimised, i));
    printf("  c @ offset %zu\n", offsetof(Optimised, c));
}

/* ════════════════════════════════════════
 *  STAGE 2 — Predict & Verify
 *
 *  Look at MysteryA and MysteryB below.
 *  BEFORE running:
 *    1. Draw the byte layout on paper
 *    2. Write your size prediction in the comment
 *    3. Run and compare
 *
 *  Fill the TODO comments with your predictions.
 * ════════════════════════════════════════ */

typedef struct {
    char   a;   /* 1 */
    char   b;   /* 1 */
    int    c;   /* 4 */
    char   d;   /* 1 */
    double e;   /* 8 */
} MysteryA;    /* TODO ← My prediction: __ bytes */

typedef struct {
    double e;   /* 8 */
    int    c;   /* 4 */
    char   a;   /* 1 */
    char   b;   /* 1 */
    char   d;   /* 1 */
} MysteryB;    /* TODO ← My prediction: __ bytes */

void stage2_demo(void)
{
    printf("\n── Stage 2: Predict vs Actual ──\n");
    printf("sizeof(MysteryA) = %zu  (your prediction?)\n", sizeof(MysteryA));
    printf("sizeof(MysteryB) = %zu  (your prediction?)\n", sizeof(MysteryB));
    printf("Savings by reordering = %zu bytes per struct\n",
           sizeof(MysteryA) - sizeof(MysteryB));
}

/* ════════════════════════════════════════
 *  STAGE 3 — Cache Line Impact
 *
 *  A CPU cache line is typically 64 bytes.
 *  If a struct fits in ONE cache line, array traversal is fast.
 *  If it SPANS two cache lines, each access may cause an extra
 *  cache miss.
 *
 *  Expected output (Stage 3):
 *
 *  Cache line = 64 bytes
 *  CacheFriendly (8B): 8 fit in one cache line
 *  CachePoor     (72B): each element SPANS a cache line boundary!
 *
 *  Uncomment the STAGE 3 block to activate.
 * ════════════════════════════════════════ */

/* ── STAGE 3: uncomment below ─────────────────────── */
/*
typedef struct {
    double value;          // 8 bytes — fits in 1 cache line
} CacheFriendly;

typedef struct {
    double value;          // 8 bytes
    char   padding[64];    // 64 bytes — forces cache line spill
} CachePoor;

void stage3_cache_demo(void)
{
    printf("\n── Stage 3: Cache Line Impact ──\n");
    printf("Cache line          = 64 bytes\n");
    printf("sizeof(CacheFriendly) = %zu  → %zu fit per cache line\n",
           sizeof(CacheFriendly), 64 / sizeof(CacheFriendly));
    printf("sizeof(CachePoor)     = %zu  → each element SPANS a boundary!\n",
           sizeof(CachePoor));
    printf("Rule: keep hot structs SMALL to maximise cache utilisation.\n");
}
*/

/* ════════════════════════════════════════
 *  DESIGN RULE SUMMARY (print at the end)
 * ════════════════════════════════════════ */
void print_rules(void)
{
    printf("\n╔════════════════════════════════════════════════╗\n");
    printf("║  STRUCT LAYOUT RULES                          ║\n");
    printf("╠════════════════════════════════════════════════╣\n");
    printf("║ 1. Order: double > int > short > char         ║\n");
    printf("║ 2. Group same-size fields together            ║\n");
    printf("║ 3. Use __attribute__((packed)) only when      ║\n");
    printf("║    memory is critical & access is sequential  ║\n");
    printf("║ 4. Use offsetof() to verify your layout       ║\n");
    printf("╚════════════════════════════════════════════════╝\n");
}

/* ════════════════════════════════════════
 *  MAIN
 * ════════════════════════════════════════ */
int main(void)
{
    printf("=== STAGE 1: Observe Padding ===\n");
    stage1_demo();

    printf("\n=== STAGE 2: Predict Sizes ===\n");
    stage2_demo();

    printf("\n=== STAGE 3: Cache Line Impact ===\n");
    /* TODO ← call stage3_cache_demo() after uncommenting */
    printf("(Uncomment Stage 3 block and call stage3_cache_demo)\n");

    print_rules();
    return 0;
}
