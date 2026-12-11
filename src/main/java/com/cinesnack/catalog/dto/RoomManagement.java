package com.cinesnack.catalog.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

public final class RoomManagement {

    private RoomManagement() {}

    public static String maGheGhepCap(String code) {
        if (code == null || !code.matches("[A-Z](?:[1-9]|[12][0-9]|30)")) return null;
        int column = Integer.parseInt(code.substring(1));
        return code.substring(0, 1) + (column % 2 == 0 ? column - 1 : column + 1);
    }

    public record Room(
        long id,
        String name,
        String type,
        String status,
        @JsonProperty("seatCount") int demGhe
    ) {}

    public record Seat(long id, String code, String type, String status) {}

    public record RoomRequest(
        @NotBlank @Size(max = 50) String name,
        @NotNull @Pattern(regexp = "2D|3D") String type,
        @NotNull @Pattern(regexp = "HOAT_DONG|NGUNG_HOAT_DONG") String status
    ) {}

    public record SetupRequest(
        @Min(1) @Max(26) int rows,
        @Min(1) @Max(30) int columns,
        @NotNull @Pattern(regexp = "THUONG|VIP|COUPLE") String type
    ) {}

    public record SeatRequest(
        @NotNull @Pattern(regexp = "[A-Z](?:[1-9]|[12][0-9]|30)") String code,
        @NotNull @Pattern(regexp = "THUONG|VIP|COUPLE") String type,
        @NotNull @Pattern(regexp = "HOAT_DONG|NGUNG_HOAT_DONG") String status
    ) {}
}
