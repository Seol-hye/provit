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

/** 스터디 */
@Entity
@Table(name = "T_STUDY")
@DynamicInsert
@Getter
@Setter
public class Study {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_STUDY")
    @SequenceGenerator(name = "SEQ_T_STUDY", sequenceName = "SEQ_T_STUDY", allocationSize = 1)
    private Long studyNum;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "USER_NUM")
    private User user;

    private String studyName;

    private String studyExplain;

    private Integer maxMembers;

    @Temporal(TemporalType.TIMESTAMP)
    private Date studyCreateDate;
}
