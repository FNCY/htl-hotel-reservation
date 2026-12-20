package pl.htl.offer;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class RoomCategoryTest {

    @Test
    void ordersStandardsFromSingleToApartment() {
        assertThat(RoomCategory.APARTAMENT.isAtLeast(RoomCategory.DWUOSOBOWY)).isTrue();
        assertThat(RoomCategory.DWUOSOBOWY.isAtLeast(RoomCategory.DWUOSOBOWY)).isTrue();
        assertThat(RoomCategory.JEDNOOSOBOWY.isAtLeast(RoomCategory.DWUOSOBOWY)).isFalse();
    }

    @Test
    void stringListConverterRoundTrip() {
        StringListConverter converter = new StringListConverter();
        List<String> values = List.of("https://cdn.example/a,b.jpg", "/img/2.jpg");
        assertThat(converter.convertToEntityAttribute(converter.convertToDatabaseColumn(values))).isEqualTo(values);
        assertThat(converter.convertToDatabaseColumn(List.of())).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isEmpty();
    }
}
