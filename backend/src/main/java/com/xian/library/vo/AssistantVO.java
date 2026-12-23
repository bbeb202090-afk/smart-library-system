package com.xian.library.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AssistantVO {

    /** BOOK / PLACE / EVENT */
    private String type;

    private String answer;

    private List<BookVO> books = new ArrayList<>();

    private List<PlaceVO> places = new ArrayList<>();

    private List<EventVO> events = new ArrayList<>();

    private List<LinkVO> links = new ArrayList<>();
}
