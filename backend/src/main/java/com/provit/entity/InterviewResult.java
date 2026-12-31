package com.provit.entity;

import java.io.Serializable;
import java.util.Date;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Getter;
import lombok.Setter;

/** 모의면접 평가 */
@Entity
@Table(name = "T_INTERVIEW_RESULT")
@IdClass(InterviewResult.Key.class)
@DynamicInsert
@Getter
@Setter
public class InterviewResult {

    @Id
    private Integer historyNum;

    @Id
    private Integer userNum;

    private Double documentConsistencyScore;

    private Double expertiseScore;

    private Double problemSolvingScore;

    private Double logicScore;

    private Double communicationScore;

    private Double totalScore;

    @Column(name = "STRENGTH")
    private String strengths;

    @Column(name = "WEAKNESS")
    private String weaknesses;

    @Column(name = "PREVIOUS_COMPARISON")
    private String comparison;

    @Column(name = "IMPROVEMENT_POINT")
    private String improvements;

    @Temporal(TemporalType.TIMESTAMP)
    private Date interviewDate;

    public record Key(Integer historyNum, Integer userNum) implements Serializable {
    }
}
