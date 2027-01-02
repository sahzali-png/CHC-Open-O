/**
 * Copyright (c) 2027. OpenO EMR. All Rights Reserved.
 * This software is published under the GPL GNU General Public License.
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA 02111-1307, USA.
 */
package ca.openosp.openo.commn.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Tests the pregnancy end-date check and the fixed list of pregnancy types in {@link Pregnancy2Action}.
 *
 * @since 2027-01-02
 */
@Tag("unit")
@DisplayName("Pregnancy2Action end date and types")
class Pregnancy2ActionEndDateTest {

    @Test
    @DisplayName("should accept a past date in yyyy-MM-dd form")
    void shouldAcceptPastDate_whenIsoFormat() {
        Date parsed = Pregnancy2Action.parseEndDate(" 2026-03-15 ");
        assertThat(parsed.toInstant().atZone(ZoneId.systemDefault()).toLocalDate())
                .isEqualTo(LocalDate.of(2026, 3, 15));
    }

    @Test
    @DisplayName("should accept today")
    void shouldAcceptToday_whenToday() {
        assertThat(Pregnancy2Action.parseEndDate(LocalDate.now().toString())).isNotNull();
    }

    @Test
    @DisplayName("should reject missing, malformed, impossible and future dates")
    void shouldRejectDate_whenNotAValidPastDate() {
        assertThat(Pregnancy2Action.parseEndDate(null)).isNull();
        assertThat(Pregnancy2Action.parseEndDate("")).isNull();
        assertThat(Pregnancy2Action.parseEndDate("15/03/2026")).isNull();
        assertThat(Pregnancy2Action.parseEndDate("2026-02-30")).isNull();
        assertThat(Pregnancy2Action.parseEndDate(LocalDate.now().plusDays(1).toString())).isNull();
    }

    @Test
    @DisplayName("should name every pregnancy type offered in eChart")
    void shouldNameEveryType_whenCodeOffered() {
        assertThat(Pregnancy2Action.PREGNANCY_CODES)
                .containsExactlyInAnyOrder("72892002", "47200007", "16356006", "34801009");
        assertThat(Pregnancy2Action.PREGNANCY_TYPES.values()).allSatisfy(name -> assertThat(name).endsWith("pregnancy"));
    }
}
