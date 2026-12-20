package pl.htl.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import pl.htl.common.DomainException;

class PasswordPolicyTest {

    @ParameterizedTest
    @ValueSource(strings = {"Haslo-1234", "Bardzo$ilne9", "Zaq1@wsxcde"})
    void acceptsPasswordMeetingAllRules(String password) {
        assertThat(PasswordPolicy.isStrong(password)).isTrue();
    }

    @ParameterizedTest(name = "odrzuca: {0}")
    @NullAndEmptySource
    @ValueSource(strings = {
        "haslo123",      // TC-03: za krótkie, bez wielkiej litery i znaku specjalnego
        "Haslo-123",     // 9 znaków
        "haslo-12345",   // bez wielkiej litery
        "Haslo-abcde",   // bez cyfry
        "Haslo123456"    // bez znaku specjalnego
    })
    void rejectsWeakPassword(String password) {
        assertThat(PasswordPolicy.isStrong(password)).isFalse();
        assertThatThrownBy(() -> PasswordPolicy.validate(password))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("10 znaków");
    }
}
