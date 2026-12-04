package com.ssthub.adapters.inbound.rest.exam;

import com.ssthub.application.exam.ResultRequestOutcome;

/** Answer of POST /api/exams/{id}/request-result: the outcome and the exam as it is now. */
public class ResultRequestResponse {

    private String outcome;
    private ExamResponse exam;

    public static ResultRequestResponse from(ResultRequestOutcome source) {
        ResultRequestResponse response = new ResultRequestResponse();
        response.outcome = source.getOutcome().name();
        response.exam = ExamResponse.from(source.getExam());
        return response;
    }

    public String getOutcome() {
        return outcome;
    }

    public ExamResponse getExam() {
        return exam;
    }
}
