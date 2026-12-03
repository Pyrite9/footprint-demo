package com.footprint.backend.dto;

// AI 기능이 켜져 있는지의 모양입니다. model은 설정한 모델 이름이고, 꺼져 있으면 null입니다.
public record AiStatusResponse(boolean enabled, String model) { }
