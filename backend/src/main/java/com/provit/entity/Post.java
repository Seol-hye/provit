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

/** 게시글 */
@Entity
@Table(name = "T_POST")
@DynamicInsert
@Getter
@Setter
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_POST")
    @SequenceGenerator(name = "SEQ_T_POST", sequenceName = "SEQ_T_POST", allocationSize = 1)
    private Long postNum;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CATEGORY_NUM")
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "USER_NUM")
    private User user;

    private String postTitle;

    private String postContent;

    private Integer postLikeCount;

    private Integer viewCount;

    private String postFile;

    @Temporal(TemporalType.TIMESTAMP)
    private Date postDate;
}
