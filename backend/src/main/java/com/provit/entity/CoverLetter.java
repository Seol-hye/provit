package com.provit.entity;

import java.util.Date;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Getter;
import lombok.Setter;

/** 자기소개서 */
@Entity
@Table(name = "T_COVER_LETTER")
@DynamicInsert
@Getter
@Setter
public class CoverLetter {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_COVER_LETTER")
    @SequenceGenerator(name = "SEQ_T_COVER_LETTER", sequenceName = "SEQ_T_COVER_LETTER", allocationSize = 1)
    private Integer letterNum;

    private Integer userNum;

    private String coverLetterTitle;

    private String growthProcess;

    private String personalityStrengthsWeaknesses;

    private String problemSolvingExperience;

    private String postJoiningAspiration;

    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt;

    @Temporal(TemporalType.TIMESTAMP)
    private Date updatedAt;
}
