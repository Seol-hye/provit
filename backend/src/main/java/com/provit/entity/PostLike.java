package com.provit.entity;

import java.io.Serializable;
import java.util.Date;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Getter;
import lombok.Setter;

/** 게시글 좋아요 */
@Entity
@Table(name = "T_POST_LIKE")
@IdClass(PostLike.Key.class)
@DynamicInsert
@Getter
@Setter
public class PostLike {

    @Id
    private Long postNum;

    @Id
    private Long userNum;

    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt;

    public record Key(Long postNum, Long userNum) implements Serializable {
    }
}
