package com.provit.dao.community.impl;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.community.CommentDAO;
import com.provit.dto.community.CommentDTO;
import com.provit.entity.Comment;
import com.provit.entity.Post;
import com.provit.entity.User;

import jakarta.persistence.EntityManager;

@Repository
public class CommentDAOImpl extends JpaDaoSupport implements CommentDAO {

    private static final String COMMENT_COLUMNS = """
            select new com.provit.dto.community.CommentDTO(
                c.commentNum as commentNum, c.post.postNum as postNum, c.user.userNum as userNum,
                c.commentContent as commentContent,
                format(c.commentDate as 'yyyy-MM-dd HH:mm:ss') as commentDate,
                c.parentCommentNum as parentCommentNum, c.isDeleted as isDeleted
            """;

    public CommentDAOImpl(EntityManager em) {
        super(em);
    }

    /** 대댓글이 원본 댓글 바로 아래에 오도록 정렬한다. */
    @Override
    public List<CommentDTO> selectCommentList(Long postNum) {
        return list(CommentDTO.class, COMMENT_COLUMNS + """
                , u.userNickname as userNickname)
                from Comment c join c.user u where c.post.postNum = :postNum
                order by coalesce(c.parentCommentNum, c.commentNum), c.commentNum
                """, "postNum", postNum);
    }

    @Override
    public List<CommentDTO> selectMyCommentList(Long userNum) {
        return list(CommentDTO.class, COMMENT_COLUMNS + """
                , u.userNickname as userNickname, p.postTitle as postTitle)
                from Comment c join c.post p join c.user u
                where u.userNum = :userNum and c.isDeleted = 0
                order by c.commentDate desc, c.commentNum desc
                """, "userNum", userNum);
    }

    @Override
    public CommentDTO selectCommentDetail(Long commentNum) {
        return one(CommentDTO.class, COMMENT_COLUMNS + ") from Comment c where c.commentNum = :commentNum",
                "commentNum", commentNum);
    }

    @Override
    @Transactional
    public int insertComment(CommentDTO dto) {
        Comment comment = new Comment();
        comment.setPost(ref(Post.class, dto.getPostNum()));
        comment.setUser(ref(User.class, dto.getUserNum()));
        comment.setCommentContent(dto.getCommentContent());
        comment.setParentCommentNum(dto.getParentCommentNum());
        comment.setIsDeleted(0);
        int rows = insert(comment);
        dto.setCommentNum(comment.getCommentNum());
        return rows;
    }

    @Override
    @Transactional
    public int updateComment(CommentDTO dto) {
        return execute("""
                update Comment c set c.commentContent = :commentContent, c.commentDate = local datetime
                where c.commentNum = :commentNum and c.user.userNum = :userNum and c.isDeleted = 0
                """, "commentContent", dto.getCommentContent(), "commentNum", dto.getCommentNum(),
                "userNum", dto.getUserNum());
    }

    /** 대댓글이 남아 있을 수 있으므로 행은 유지하고 내용만 바꾼다. 관리자가 아니면 본인 댓글만 가능하다. */
    @Override
    @Transactional
    public int deleteComment(Map<String, Object> params) {
        String update = """
                update Comment c set c.isDeleted = 1, c.commentContent = '삭제된 댓글입니다.'
                where c.commentNum = :commentNum and c.isDeleted = 0
                """;
        if ("ADMIN".equals(params.get("userType"))) {
            return execute(update, "commentNum", params.get("commentNum"));
        }
        return execute(update + " and c.user.userNum = :userNum",
                "commentNum", params.get("commentNum"), "userNum", params.get("userNum"));
    }
}
