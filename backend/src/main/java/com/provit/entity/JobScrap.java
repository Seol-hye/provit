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

/** 관심 공고 */
@Entity
@Table(name = "T_JOB_SCRAP")
@IdClass(JobScrap.Key.class)
@DynamicInsert
@Getter
@Setter
public class JobScrap {

    @Id
    private Long recruitmentNum;

    @Id
    private Long userNum;

    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt;

    public record Key(Long recruitmentNum, Long userNum) implements Serializable {
    }
}
