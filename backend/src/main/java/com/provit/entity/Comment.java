package com.provit.entity;

import java.util.Date;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Getter;
import lombok.Setter;

/** 댓글 */
@Entity
@Table(name = "T_COMMENT")
@DynamicInsert
@Getter
@Setter
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_COMMENT")
    @SequenceGenerator(name = "SEQ_T_COMMENT", sequenceName = "SEQ_T_COMMENT", allocationSize = 1)
    private Long commentNum;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "POST_NUM")
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "USER_NUM")
    private User user;

    private String commentContent;

    @Temporal(TemporalType.TIMESTAMP)
    private Date commentDate;

    private Long parentCommentNum;

    private Integer isDeleted;
}
