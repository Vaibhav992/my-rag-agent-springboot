package com.airesearch.service;

import com.airesearch.dto.Verdict;
import com.airesearch.entity.Citation;
import java.util.List;

public interface AnswerVerifier {

    Verdict verify(String question, List<Citation> sources, String answer);
}
