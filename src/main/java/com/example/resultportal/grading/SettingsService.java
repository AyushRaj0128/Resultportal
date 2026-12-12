package com.example.resultportal.grading;

import com.example.resultportal.common.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SettingsService {

    private final AppSettingRepository settingRepository;
    private final GradeSchemeRepository gradeSchemeRepository;

    @Transactional(readOnly = true)
    public Map<String, String> getAllSettings() {
        Map<String, String> map = new LinkedHashMap<>();
        settingRepository.findAll().forEach(s -> map.put(s.getSettingKey(), s.getSettingValue()));
        return map;
    }

    @Transactional
    public Map<String, String> updateSettings(Map<String, String> updates) {
        updates.forEach((k, v) -> {
            AppSetting s = settingRepository.findById(k).orElse(new AppSetting(k, v));
            s.setSettingValue(v);
            settingRepository.save(s);
        });
        return getAllSettings();
    }

    public BigDecimal getDecimal(String key, String defaultVal) {
        return new BigDecimal(settingRepository.findById(key).map(AppSetting::getSettingValue).orElse(defaultVal));
    }

    public int getInt(String key, int defaultVal) {
        return settingRepository.findById(key).map(s -> Integer.parseInt(s.getSettingValue())).orElse(defaultVal);
    }

    public boolean getBoolean(String key, boolean defaultVal) {
        return settingRepository.findById(key).map(s -> Boolean.parseBoolean(s.getSettingValue())).orElse(defaultVal);
    }

    public String getString(String key, String defaultVal) {
        return settingRepository.findById(key).map(AppSetting::getSettingValue).orElse(defaultVal);
    }

    @Transactional(readOnly = true)
    public List<GradeScheme> getGradeScheme() {
        return gradeSchemeRepository.findAllByOrderByMinPercentDesc();
    }

    @Transactional
    public List<GradeScheme> updateGradeScheme(List<GradeScheme> items) {
        if (items == null || items.isEmpty()) throw new BadRequestException("Grade scheme cannot be empty");
        List<GradeScheme> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(GradeScheme::getMinPercent));
        if (sorted.get(0).getMinPercent().compareTo(BigDecimal.ZERO) != 0) {
            throw new BadRequestException("Lowest grade band must start at 0");
        }
        if (sorted.get(sorted.size() - 1).getMaxPercent().compareTo(new BigDecimal("100")) != 0) {
            throw new BadRequestException("Highest grade band must end at 100");
        }
        for (int i = 0; i < sorted.size(); i++) {
            GradeScheme cur = sorted.get(i);
            if (cur.getMaxPercent().compareTo(cur.getMinPercent()) < 0) {
                throw new BadRequestException("maxPercent must be >= minPercent for " + cur.getLetter());
            }
            if (i > 0) {
                GradeScheme prev = sorted.get(i - 1);
                BigDecimal expectedMin = prev.getMaxPercent().add(new BigDecimal("0.01"));
                if (cur.getMinPercent().compareTo(expectedMin) != 0) {
                    throw new BadRequestException("Grade ranges must not overlap or leave gaps between " + prev.getLetter() + " and " + cur.getLetter());
                }
            }
        }
        gradeSchemeRepository.deleteAll();
        gradeSchemeRepository.flush();
        return gradeSchemeRepository.saveAll(sorted).stream()
                .sorted(Comparator.comparing(GradeScheme::getMinPercent).reversed())
                .toList();
    }
}
