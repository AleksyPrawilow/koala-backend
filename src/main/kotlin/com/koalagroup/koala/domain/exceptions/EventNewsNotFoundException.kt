package com.koalagroup.koala.domain.exceptions

class EventNewsNotFoundException(id: Long) : RuntimeException("Event news item with id $id was not found.")
