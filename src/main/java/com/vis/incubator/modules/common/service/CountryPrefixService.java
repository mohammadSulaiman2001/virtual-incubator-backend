package com.vis.incubator.modules.common.service;

import com.vis.incubator.modules.common.dto.CountryPrefixDto;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class CountryPrefixService {

    private static final List<CountryPrefixDto> COUNTRY_PREFIXES = List.of(
            // GCC & Arab World
            new CountryPrefixDto("SA", "+966", "Saudi Arabia", "المملكة العربية السعودية", "🇸🇦"),
            new CountryPrefixDto("AE", "+971", "United Arab Emirates", "الإمارات العربية المتحدة", "🇦🇪"),
            new CountryPrefixDto("EG", "+20", "Egypt", "مصر", "🇪🇬"),
            new CountryPrefixDto("JO", "+962", "Jordan", "الأردن", "🇯🇴"),
            new CountryPrefixDto("KW", "+965", "Kuwait", "الكويت", "🇰🇼"),
            new CountryPrefixDto("QA", "+974", "Qatar", "قطر", "🇶🇦"),
            new CountryPrefixDto("BH", "+973", "Bahrain", "البحرين", "🇧🇭"),
            new CountryPrefixDto("OM", "+968", "Oman", "عُمان", "🇴🇲"),
            new CountryPrefixDto("LB", "+961", "Lebanon", "لبنان", "🇱🇧"),
            new CountryPrefixDto("PS", "+970", "Palestine", "فلسطين", "🇵🇸"),
            new CountryPrefixDto("IQ", "+964", "Iraq", "العراق", "🇮🇶"),
            new CountryPrefixDto("MA", "+212", "Morocco", "المغرب", "🇲🇦"),
            new CountryPrefixDto("TN", "+216", "Tunisia", "تونس", "🇹🇳"),
            new CountryPrefixDto("DZ", "+213", "Algeria", "الجزائر", "🇩🇿"),
            new CountryPrefixDto("SD", "+249", "Sudan", "السودان", "🇸🇩"),
            new CountryPrefixDto("LY", "+218", "Libya", "ليبيا", "🇱🇾"),
            new CountryPrefixDto("SY", "+963", "Syria", "سوريا", "🇸🇾"),
            new CountryPrefixDto("YE", "+967", "Yemen", "اليمن", "🇾🇪"),
            new CountryPrefixDto("MR", "+222", "Mauritania", "موريتانيا", "🇲🇷"),
            new CountryPrefixDto("SO", "+252", "Somalia", "الصومال", "🇸🇴"),
            new CountryPrefixDto("DJ", "+253", "Djibouti", "جيبوتي", "🇩🇯"),
            new CountryPrefixDto("KM", "+269", "Comoros", "جزر القمر", "🇰🇲"),

            // North America & Europe
            new CountryPrefixDto("US", "+1", "United States", "الولايات المتحدة", "🇺🇸"),
            new CountryPrefixDto("CA", "+1", "Canada", "كندا", "🇨🇦"),
            new CountryPrefixDto("GB", "+44", "United Kingdom", "المملكة المتحدة", "🇬🇧"),
            new CountryPrefixDto("DE", "+49", "Germany", "ألمانيا", "🇩🇪"),
            new CountryPrefixDto("FR", "+33", "France", "فرنسا", "🇫🇷"),
            new CountryPrefixDto("IT", "+39", "Italy", "إيطاليا", "🇮🇹"),
            new CountryPrefixDto("ES", "+34", "Spain", "إسبانيا", "🇪🇸"),
            new CountryPrefixDto("NL", "+31", "Netherlands", "هولندا", "🇳🇱"),
            new CountryPrefixDto("CH", "+41", "Switzerland", "سويسرا", "🇨🇭"),
            new CountryPrefixDto("SE", "+46", "Sweden", "السويد", "🇸🇪"),
            new CountryPrefixDto("NO", "+47", "Norway", "النرويج", "🇳🇴"),
            new CountryPrefixDto("DK", "+45", "Denmark", "الدنمارك", "🇩🇰"),
            new CountryPrefixDto("TR", "+90", "Turkey", "تركيا", "🇹🇷"),
            new CountryPrefixDto("RU", "+7", "Russia", "روسيا", "🇷🇺"),

            // Asia & Oceania
            new CountryPrefixDto("IN", "+91", "India", "الهند", "🇮🇳"),
            new CountryPrefixDto("PK", "+92", "Pakistan", "باكستان", "🇵🇰"),
            new CountryPrefixDto("CN", "+86", "China", "الصين", "🇨🇳"),
            new CountryPrefixDto("JP", "+81", "Japan", "اليابان", "🇯🇵"),
            new CountryPrefixDto("KR", "+82", "South Korea", "كوريا الجنوبية", "🇰🇷"),
            new CountryPrefixDto("SG", "+65", "Singapore", "سنغافورة", "🇸🇬"),
            new CountryPrefixDto("MY", "+60", "Malaysia", "ماليزيا", "🇲🇾"),
            new CountryPrefixDto("ID", "+62", "Indonesia", "إندونيسيا", "🇮🇩"),
            new CountryPrefixDto("AU", "+61", "Australia", "أستراليا", "🇦🇺"),
            new CountryPrefixDto("NZ", "+64", "New Zealand", "نيوزيلندا", "🇳🇿"),

            // South America & Africa
            new CountryPrefixDto("BR", "+55", "Brazil", "البرازيل", "🇧🇷"),
            new CountryPrefixDto("AR", "+54", "Argentina", "الأرجنتين", "🇦🇷"),
            new CountryPrefixDto("MX", "+52", "Mexico", "المكسيك", "🇲🇽"),
            new CountryPrefixDto("ZA", "+27", "South Africa", "جنوب أفريقيا", "🇿🇦"),
            new CountryPrefixDto("NG", "+234", "Nigeria", "نيجيريا", "🇳🇬"),
            new CountryPrefixDto("KE", "+254", "Kenya", "كينيا", "🇰🇪")
    );

    public List<CountryPrefixDto> getAllCountryPrefixes() {
        return Collections.unmodifiableList(COUNTRY_PREFIXES);
    }
}
