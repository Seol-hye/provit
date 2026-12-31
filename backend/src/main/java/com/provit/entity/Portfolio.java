package com.provit.entity;

import java.util.Date;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Getter;
import lombok.Setter;

/** 포트폴리오. 번호는 파일 저장 전에 먼저 발급한다. */
@Entity
@Table(name = "T_PORTFOLIO")
@DynamicInsert
@Getter
@Setter
public class Portfolio {

    @Id
    private Integer portfolioNum;

    private Integer userNum;

    private String portfolioTitle;

    private String fileUrl;

    private String originalFileName;

    private String savedFileName;

    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt;

    @Temporal(TemporalType.TIMESTAMP)
    private Date updatedAt;
}
