package com.provit.entity;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** 직무 */
@Entity
@Table(name = "T_JOB")
@DynamicInsert
@Getter
@Setter
public class Job {

    @Id
    private String jobCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "OCCUPATION_CODE")
    private Occupation occupation;

    private String jobName;
}
