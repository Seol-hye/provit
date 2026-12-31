package com.provit.entity;

import java.util.Date;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Convert;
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

/** 회원 */
@Entity
@Table(name = "T_USER")
@DynamicInsert
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_USER")
    @SequenceGenerator(name = "SEQ_T_USER", sequenceName = "SEQ_T_USER", allocationSize = 1)
    private Long userNum;

    private String userName;

    private String userNickname;

    @Convert(converter = DateOnlyConverter.class)
    private Date userBirthDate;

    private String userEmail;

    private String userPw;

    @Temporal(TemporalType.TIMESTAMP)
    private Date userRegisterDate;

    private String userType;

    private Integer userIsDeleted;

    private Integer userTokenVersion;

    @Temporal(TemporalType.TIMESTAMP)
    private Date blockedDate;

    /** 대표 이력서 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "MAIN_RESUME_NUM")
    private Resume mainResume;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "OCCUPATION_CODE")
    private Occupation occupation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "JOB_CODE")
    private Job job;
}
