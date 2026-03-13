import javax.swing.tree.TreeNode;

/**
 * @Description: $
 * @Author: xrh
 * @Date: $
 */
class Solution {
    public boolean isValidBST(TreeNode root) {
        if(root==null){
            return true;
        }
        return isValid(root, Long.MIN_VALUE, Long.MAX_VALUE);
    }

    public boolean isValid(TreeNode treeNode,long lower,long upper){
        if(treeNode.left==null && treeNode.right==null){
            return true;
        }
        if (treeNode.val <= lower || treeNode.val >= upper) {
            return false;
        }
        return isValid(treeNode.left,lower,treeNode.val) && isValid(treeNode.right,treeNode.val,upper);
    }
}
