package com.br.spbemestar.dto;

import java.util.List;

public record GeocodeResponse(List<Place> places) {

    public record Place(String name, String detail, double latitude, double longitude) {
    }
}
