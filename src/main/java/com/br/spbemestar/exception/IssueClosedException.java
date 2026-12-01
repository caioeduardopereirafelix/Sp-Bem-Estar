package com.br.spbemestar.exception;

import org.springframework.http.HttpStatus;

public class IssueClosedException extends ApiException {

    public IssueClosedException(Long issueId) {
        super(HttpStatus.CONFLICT, "Chamado encerrado", "O chamado " + issueId + " já foi encerrado.");
    }
}
