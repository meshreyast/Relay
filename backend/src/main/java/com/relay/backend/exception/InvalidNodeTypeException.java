package com.relay.backend.exception;

import org.springframework.http.HttpStatus;

public class InvalidNodeTypeException extends ApiException{

    public InvalidNodeTypeException(String nodeId, String nodeType) {
        super("Node '" + nodeId + "' has unknown type '" + nodeType + "'",
                "invalid_node_type",
                HttpStatus.BAD_REQUEST
        );
    }
}
