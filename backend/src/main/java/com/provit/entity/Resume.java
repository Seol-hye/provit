package com.provit.entity;

import java.util.Date;

import org.hibernate.Length;
import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Column;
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

/** 이력서 */
@Entity
@Table(name = "T_RESUME")
@DynamicInsert
@Getter
@Setter
public class Resume {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_RESUME")
    @SequenceGenerator(name = "SEQ_T_RESUME", sequenceName = "SEQ_T_RESUME", allocationSize = 1)
    private Long resumeNum;

    private Long userNum;

    private String resumeTitle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "OCCUPATION_CODE")
    private Occupation occupation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "JOB_CODE")
    private Job job;

    private String highestLevel;

    @Column(length = Length.LONG32)
    private String motivation;

    private String desiredLocation;

    private String desiredWorkType;

    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt;

    @Temporal(TemporalType.TIMESTAMP)
    private Date updatedAt;
}
