package com.contract.compare.service;

import com.contract.compare.entity.CompareHistory;
import com.contract.compare.repository.CompareHistoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class HistoryService {
    
    @Autowired
    private CompareHistoryRepository historyRepository;
    
    public CompareHistory saveHistory(String file1Name, String file2Name,
                                        String file1Type, String file2Type,
                                        String compareType, String ignoreRules,
                                        int differenceCount) {
        CompareHistory history = new CompareHistory();
        history.setFile1Name(file1Name);
        history.setFile2Name(file2Name);
        history.setFile1Type(file1Type);
        history.setFile2Type(file2Type);
        history.setCompareType(compareType);
        history.setIgnoreRules(ignoreRules);
        history.setDifferenceCount(differenceCount);
        
        return historyRepository.save(history);
    }
    
    public Page<CompareHistory> getHistoryPage(int page, int size) {
        return historyRepository.findAllByOrderByCompareTimeDesc(
            PageRequest.of(page, size, Sort.by("compareTime").descending())
        );
    }
    
    public List<CompareHistory> getRecentHistory() {
        return historyRepository.findTop10ByOrderByCompareTimeDesc();
    }
    
    public void deleteHistory(Long id) {
        historyRepository.deleteById(id);
    }
    
    public void clearAllHistory() {
        historyRepository.deleteAll();
    }
}
