package com.provit.entity;

import java.util.Date;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Getter;
import lombok.Setter;

/** 모의면접 질문과 답변. 번호는 저장 전에 먼저 발급한다. */
@Entity
@Table(name = "T_INTERVIEW_HISTORY")
@DynamicInsert
@Getter
@Setter
public class InterviewHistory {

    @Id
    private Integer historyNum;

    private Integer userNum;

    @Column(name = "QUESTION1")
    private String question1;

    @Column(name = "ANSWER1")
    private String answer1;

    @Column(name = "QUESTION2")
    private String question2;

    @Column(name = "ANSWER2")
    private String answer2;

    @Column(name = "QUESTION3")
    private String question3;

    @Column(name = "ANSWER3")
    private String answer3;

    @Column(name = "QUESTION4")
    private String question4;

    @Column(name = "ANSWER4")
    private String answer4;

    @Column(name = "QUESTION5")
    private String question5;

    @Column(name = "ANSWER5")
    private String answer5;

    @Temporal(TemporalType.TIMESTAMP)
    private Date interviewDate;
}
