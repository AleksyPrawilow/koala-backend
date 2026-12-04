package com.koalagroup.koala.domain.exceptions

/**
 * Business validation that spans several fields (e.g. date ranges). Returned in the same shape as bean
 * validation errors, so the frontend can show each message next to its field.
 */
class FieldValidationException(val fields: Map<String, String>) :
    RuntimeException(fields.entries.joinToString("; ") { "${it.key}: ${it.value}" })
