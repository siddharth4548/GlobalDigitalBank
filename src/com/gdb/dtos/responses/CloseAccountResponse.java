package com.gdb.dtos.responses;

import com.gdb.dtos.CloseAccountDTO;

public class CloseAccountResponse {
    private CloseAccountDTO closeAccountDTO;
    private int httpStatusCode;
    private String message;

    public CloseAccountResponse(CloseAccountDTO closeAccountDTO) {
        this.closeAccountDTO = closeAccountDTO;
    }

    public CloseAccountDTO getCloseAccountDTO() {
        return closeAccountDTO;
    }

    public void setCloseAccountDTO(CloseAccountDTO closeAccountDTO) {
        this.closeAccountDTO = closeAccountDTO;
    }

    public int getHttpStatusCode() {
        return httpStatusCode;
    }

    public void setHttpStatusCode(int httpStatusCode) {
        this.httpStatusCode = httpStatusCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
