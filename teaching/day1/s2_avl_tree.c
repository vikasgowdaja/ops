/*
 * ============================================================
 *  SESSION 2 — Self-Balancing AVL Tree
 *  File: s2_avl_tree.c
 *
 *  Concept Goal
 *  ────────────
 *  A BST degenerates to O(n) when sorted data is inserted.
 *  AVL fixes this by keeping |height(left) - height(right)| ≤ 1
 *  after every insert → guaranteed O(log n).
 *
 *  3-Stage Progression
 *  ───────────────────
 *  STAGE 1  BST insert + in-order print (no balancing yet)
 *           Insert: 30, 20, 40, 10, 25
 *           Expected:  10 20 25 30 40   (sorted = correct BST)
 *
 *  STAGE 2  Add height tracking + balance factor display
 *           Expected: each node shows BF (balance factor)
 *
 *  STAGE 3  Add rotations → true AVL
 *           Insert: 10, 20, 30  (triggers left rotation)
 *           Expected tree stays balanced, BF ≤ 1 everywhere
 *
 *  Compile
 *  ───────
 *  gcc -Wall -o s2avl s2_avl_tree.c && ./s2avl
 * ============================================================
 */

#include <stdio.h>
#include <stdlib.h>

/* ─────────────────────────────────────────
 *  Node structure
 *  (We add height in Stage 2 — it's already here so you
 *   don't need to restructure your Stage 1 code)
 * ───────────────────────────────────────── */
typedef struct Node {
    int          data;
    int          height;   /* used from Stage 2 onward */
    struct Node *left;
    struct Node *right;
} Node;

/* ════════════════════════════════════════
 *  UTILITY HELPERS  (provided for you)
 * ════════════════════════════════════════ */

static int max(int a, int b) { return a > b ? a : b; }

/* Return height of a node (NULL = -1 so leaf = 0) */
int height(Node *n)
{
    return n == NULL ? -1 : n->height;
}

/* Recompute height of n from its children */
void update_height(Node *n)
{
    if (n) n->height = 1 + max(height(n->left), height(n->right));
}

/* Balance factor: positive = left-heavy, negative = right-heavy */
int balance_factor(Node *n)
{
    return n == NULL ? 0 : height(n->left) - height(n->right);
}

/* Allocate a new node */
Node *new_node(int data)
{
    Node *n   = (Node *)malloc(sizeof(Node));
    n->data   = data;
    n->height = 0;
    n->left   = NULL;
    n->right  = NULL;
    return n;
}

/* ════════════════════════════════════════
 *  STAGE 1 — Plain BST Insert
 *
 *  Fill the TODO to insert data into a BST.
 *  No balancing yet — just left/right comparison.
 *
 *  Expected in-order output:
 *    10 20 25 30 40
 * ════════════════════════════════════════ */

Node *bst_insert(Node *root, int data)
{
    if (root == NULL)
        return new_node(data);

    /* TODO ← if data < root->data, recurse left
              if data > root->data, recurse right
              return root                              */

    return root; /* replace this line */
}

void inorder_print(Node *root)
{
    if (root == NULL) return;
    inorder_print(root->left);
    printf("%d ", root->data);
    inorder_print(root->right);
}

/* ════════════════════════════════════════
 *  STAGE 2 — Balance Factor Display
 *
 *  After calling update_height() in bst_insert (or a new
 *  avl_insert), print each node's BF during in-order traversal.
 *
 *  Update bst_insert to call update_height(root) before return.
 *
 *  Expected (insert 30,20,40,10,25):
 *
 *  In-order with balance factors:
 *  10(BF=0) 20(BF=0) 25(BF=0) 30(BF=1) 40(BF=0)
 *
 *  (30 has BF=1 because its left subtree is taller by 1)
 * ════════════════════════════════════════ */

void inorder_with_bf(Node *root)
{
    if (root == NULL) return;
    inorder_with_bf(root->left);
    /* TODO ← printf("%d(BF=%d) ", root->data, balance_factor(root)); */
    inorder_with_bf(root->right);
}

/* ════════════════════════════════════════
 *  STAGE 3 — AVL Rotations
 *
 *  Four rotation cases:
 *
 *   Case        | BF of node | BF of child | Fix
 *  ─────────────────────────────────────────────
 *   Left-Left   | > +1       | >= 0        | rotate_right(node)
 *   Right-Right | < -1       | <= 0        | rotate_left(node)
 *   Left-Right  | > +1       | < 0         | rotate_left(left) then rotate_right(node)
 *   Right-Left  | < -1       | > 0         | rotate_right(right) then rotate_left(node)
 *
 *  Uncomment and complete the rotation functions below.
 *  Then replace calls to bst_insert with avl_insert.
 *
 *  Expected (insert 10, 20, 30 — triggers Left-Left):
 *
 *  Without AVL:  10 → 20 → 30  (right-skewed, height=2)
 *  With    AVL:  20 is root, BF=0, height=1
 *  In-order: 10 20 30   (still sorted, but balanced)
 * ════════════════════════════════════════ */

/* ── STAGE 3: uncomment & complete ──────────────── */
/*
Node *rotate_right(Node *y)
{
    Node *x  = y->left;
    Node *T2 = x->right;

    // TODO ← perform rotation:
    //   x->right = y;
    //   y->left  = T2;
    //   update heights (y first, then x)
    //   return x (new root)

    (void)T2;
    return y;
}

Node *rotate_left(Node *x)
{
    // TODO ← mirror of rotate_right
    return x;
}

Node *avl_insert(Node *root, int data)
{
    // Step 1: normal BST insert
    if (root == NULL) return new_node(data);

    if (data < root->data)
        root->left  = avl_insert(root->left, data);
    else if (data > root->data)
        root->right = avl_insert(root->right, data);
    else
        return root;  // duplicate

    // Step 2: update height
    update_height(root);

    // Step 3: get balance factor
    int bf = balance_factor(root);

    // Step 4: apply rotation if unbalanced
    // TODO ← Left-Left case
    // TODO ← Right-Right case
    // TODO ← Left-Right case
    // TODO ← Right-Left case

    return root;
}
*/

/* ════════════════════════════════════════
 *  FREE TREE  (always clean up)
 * ════════════════════════════════════════ */
void free_tree(Node *root)
{
    if (root == NULL) return;
    free_tree(root->left);
    free_tree(root->right);
    free(root);
}

/* ════════════════════════════════════════
 *  MAIN
 * ════════════════════════════════════════ */
int main(void)
{
    /* ── Stage 1 ── */
    printf("=== STAGE 1: BST Insert + In-Order ===\n");
    Node *root = NULL;
    int values[] = {30, 20, 40, 10, 25};
    for (int i = 0; i < 5; i++)
        root = bst_insert(root, values[i]);

    printf("In-order: ");
    inorder_print(root);
    printf("\n");
    free_tree(root);
    root = NULL;

    /* ── Stage 2 ── */
    printf("\n=== STAGE 2: Balance Factors ===\n");
    for (int i = 0; i < 5; i++)
        root = bst_insert(root, values[i]);   /* update_height inside bst_insert */

    printf("In-order with BF: ");
    inorder_with_bf(root);
    printf("\n");
    free_tree(root);
    root = NULL;

    /* ── Stage 3 ── */
    printf("\n=== STAGE 3: AVL Balanced Insert ===\n");
    printf("(Uncomment avl_insert and replace calls below)\n");

    int skewed[] = {10, 20, 30};   /* right-skewed without AVL */
    for (int i = 0; i < 3; i++)
        root = bst_insert(root, skewed[i]); /* TODO ← change to avl_insert */

    printf("In-order: ");
    inorder_print(root);
    printf("\nRoot data (should be 20 after AVL): %d\n", root ? root->data : -1);
    free_tree(root);

    return 0;
}
