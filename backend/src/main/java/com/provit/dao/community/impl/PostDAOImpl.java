package com.provit.dao.community.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.community.PostDAO;
import com.provit.dto.community.PostDTO;
import com.provit.dto.community.PostSearchDTO;
import com.provit.entity.Category;
import com.provit.entity.Post;
import com.provit.entity.PostLike;
import com.provit.entity.User;

import jakarta.persistence.EntityManager;

/**
 * 게시글 데이터 접근 구현체 (T_POST, T_POST_LIKE 테이블)
 */
@Repository
public class PostDAOImpl extends JpaDaoSupport implements PostDAO {

    private static final String SELECT_SUMMARY = """
            select new com.provit.dto.community.PostDTO(
                p.postNum as postNum, c.categoryNum as categoryNum, c.categoryName as categoryName,
                u.userNum as userNum, u.userNickname as userNickname, p.postTitle as postTitle,
                p.postLikeCount as postLikeCount, p.viewCount as viewCount, p.postDate as postDate,
                cast((select count(m) from Comment m where m.post = p) as Integer) as commentCount)
            from Post p join p.category c join p.user u
            """;

    public PostDAOImpl(EntityManager em) {
        super(em);
    }

    @Override
    public List<PostDTO> selectPostList(PostSearchDTO search) {
        List<Object> params = new ArrayList<>();
        String where = where(search, params);
        return query(PostDTO.class, SELECT_SUMMARY + where + " order by p.postNum desc", params.toArray())
                .setFirstResult(search.getOffset()).setMaxResults(search.getPageSize()).getResultList();
    }

    @Override
    public int countPosts(PostSearchDTO search) {
        List<Object> params = new ArrayList<>();
        String where = where(search, params);
        return count("select count(p) from Post p join p.user u " + where, params.toArray());
    }

    /** 값이 넘어온 조건만 붙인다. 검색할 때는 블라인드 게시글을 제외한다. */
    private String where(PostSearchDTO search, List<Object> params) {
        List<String> conditions = new ArrayList<>();
        if (search.getAuthorUserNum() != null) {
            conditions.add("u.userNum = :authorUserNum");
            params.addAll(List.of("authorUserNum", search.getAuthorUserNum()));
        }
        if (search.getCategoryNum() != null) {
            conditions.add("p.category.categoryNum = :categoryNum");
            params.addAll(List.of("categoryNum", search.getCategoryNum()));
        }
        if (search.getKeyword() != null && !search.getKeyword().isEmpty()) {
            conditions.add("p.postTitle <> '관리자에 의해 블라인드 처리된 게시물입니다.'");
            String type = search.getSearchType() == null ? "" : search.getSearchType();
            conditions.add(switch (type) {
                case "TITLE" -> "p.postTitle like :keyword";
                case "CONTENT" -> "p.postContent like :keyword";
                case "WRITER" -> "u.userNickname like :keyword";
                default -> "(p.postTitle like :keyword or p.postContent like :keyword or u.userNickname like :keyword)";
            });
            params.addAll(List.of("keyword", "%" + search.getKeyword() + "%"));
        }
        return conditions.isEmpty() ? "" : "where " + String.join(" and ", conditions);
    }

    /** 조회수와 좋아요 수를 기준으로 인기 게시글을 조회한다. */
    @Override
    public List<PostDTO> selectPopularPosts(int limit) {
        return query(PostDTO.class, SELECT_SUMMARY + "order by p.viewCount + p.postLikeCount * 10 desc, p.postNum desc")
                .setMaxResults(limit).getResultList();
    }

    @Override
    public PostDTO selectPostDetail(Long postNum) {
        return one(PostDTO.class, """
                select new com.provit.dto.community.PostDTO(
                    p.postNum as postNum, c.categoryNum as categoryNum, c.categoryName as categoryName,
                    u.userNum as userNum, u.userNickname as userNickname, p.postTitle as postTitle,
                    p.postContent as postContent, p.postLikeCount as postLikeCount, p.viewCount as viewCount,
                    p.postFile as postFile, p.postDate as postDate)
                from Post p join p.category c join p.user u where p.postNum = :postNum
                """, "postNum", postNum);
    }

    @Override
    @Transactional
    public int updateViewCount(Long postNum) {
        return execute("update Post p set p.viewCount = p.viewCount + 1 where p.postNum = :postNum", "postNum", postNum);
    }

    @Override
    @Transactional
    public int insertPost(PostDTO dto) {
        Post post = new Post();
        post.setCategory(ref(Category.class, dto.getCategoryNum()));
        post.setUser(ref(User.class, dto.getUserNum()));
        post.setPostTitle(dto.getPostTitle());
        post.setPostContent(dto.getPostContent());
        post.setPostFile(dto.getPostFile());
        int rows = insert(post);
        dto.setPostNum(post.getPostNum());
        return rows;
    }

    @Override
    @Transactional
    public int updatePost(PostDTO dto) {
        return execute("""
                update Post p
                set p.category = :category, p.postTitle = :postTitle, p.postContent = :postContent,
                    p.postFile = :postFile
                where p.postNum = :postNum and p.user.userNum = :userNum
                """, "category", ref(Category.class, dto.getCategoryNum()), "postTitle", dto.getPostTitle(),
                "postContent", dto.getPostContent(), "postFile", dto.getPostFile(), "postNum", dto.getPostNum(),
                "userNum", dto.getUserNum());
    }

    /** 관리자가 아니면 본인이 쓴 글만 삭제할 수 있다. */
    @Override
    @Transactional
    public int deletePost(Map<String, Object> params) {
        if ("ADMIN".equals(params.get("userType"))) {
            return execute("delete from Post p where p.postNum = :postNum", "postNum", params.get("postNum"));
        }
        return execute("delete from Post p where p.postNum = :postNum and p.user.userNum = :userNum",
                "postNum", params.get("postNum"), "userNum", params.get("userNum"));
    }

    @Override
    public int checkPostLike(Map<String, Object> params) {
        return count("select count(*) from PostLike l where l.postNum = :postNum and l.userNum = :userNum",
                "postNum", params.get("postNum"), "userNum", params.get("userNum"));
    }

    @Override
    @Transactional
    public int insertPostLike(Map<String, Object> params) {
        PostLike like = new PostLike();
        like.setPostNum((Long) params.get("postNum"));
        like.setUserNum((Long) params.get("userNum"));
        return insert(like);
    }

    @Override
    @Transactional
    public int deletePostLike(Map<String, Object> params) {
        return execute("delete from PostLike l where l.postNum = :postNum and l.userNum = :userNum",
                "postNum", params.get("postNum"), "userNum", params.get("userNum"));
    }

    @Override
    @Transactional
    public int updatePostLikeCount(Map<String, Object> params) {
        return execute("update Post p set p.postLikeCount = p.postLikeCount + :amount where p.postNum = :postNum",
                "amount", params.get("amount"), "postNum", params.get("postNum"));
    }
}
