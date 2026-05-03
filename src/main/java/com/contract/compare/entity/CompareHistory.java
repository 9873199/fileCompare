package com.contract.compare.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "compare_history")
public class CompareHistory {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "file1_name", length = 255)
    private String file1Name;
    
    @Column(name = "file2_name", length = 255)
    private String file2Name;
    
    @Column(name = "file1_type", length = 50)
    private String file1Type;
    
    @Column(name = "file2_type", length = 50)
    private String file2Type;
    
    @Column(name = "compare_time")
    private LocalDateTime compareTime;
    
    @Column(name = "compare_type", length = 50)
    private String compareType;
    
    @Column(name = "ignore_rules", columnDefinition = "TEXT")
    private String ignoreRules;
    
    @Column(name = "difference_count")
    private Integer differenceCount;
    
    @PrePersist
    public void prePersist() {
        if (compareTime == null) {
            compareTime = LocalDateTime.now();
        }
    }
}
