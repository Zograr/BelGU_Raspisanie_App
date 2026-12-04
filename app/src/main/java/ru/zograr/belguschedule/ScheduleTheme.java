package ru.zograr.belguschedule;

import android.graphics.Color;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

final class ScheduleTheme {
    enum Category {
        LIGHT("Светлые"),
        DARK("Тёмные"),
        AMOLED("AMOLED");

        final String label;

        Category(String label) {
            this.label = label;
        }
    }

    // Keep the order within each category consistent in the gallery.
    static final List<ScheduleTheme> ALL = Collections.unmodifiableList(Arrays.asList(
            new ScheduleTheme("green_light", "Зелёная светлая", Category.LIGHT,
                    0xFF1C5E2F, 0xFF3D894F, 0xFFE1F1E5,
                    0xFFF8FAF7, 0xFFFFFFFC, 0xFF1C201D, 0xFF58635B, 0xFFDCE5DD,
                    0xFF18562A, 0xFF3A894B,
                    0xFFEEF6F0, 0xFFC1D7C6, 0xFFE2F0E5, 0xFF9BBFA4, 0xFF1D5D2F,
                    R.drawable.widget_root_green_light, R.drawable.widget_badge_green_light,
                    R.drawable.widget_line_green_light),
            new ScheduleTheme("blue_light", "Синяя светлая", Category.LIGHT,
                    0xFF184E7D, 0xFF3474B2, 0xFFE0EFFC,
                    0xFFF7FAFD, 0xFFFFFFFF, 0xFF191F26, 0xFF53606E, 0xFFD5E2EE,
                    0xFF1C548A, 0xFF408ACC,
                    0xFFEBF5FD, 0xFFA6C8E5, 0xFFDEEEFB, 0xFF88B5DD, 0xFF184E7D,
                    R.drawable.widget_root_blue_light, R.drawable.widget_badge_blue_light,
                    R.drawable.widget_line_blue_light),
            new ScheduleTheme("purple_light", "Фиолетовая светлая", Category.LIGHT,
                    0xFF59348A, 0xFF7E57C2, 0xFFF1E8FF,
                    0xFFFBF8FF, 0xFFFFFFFF, 0xFF201C26, 0xFF60566E, 0xFFE4DAEF,
                    0xFF563284, 0xFF8963C9,
                    0xFFF8F2FF, 0xFFCDB7EB, 0xFFF0E6FC, 0xFFB497DE, 0xFF59348A,
                    R.drawable.widget_root_purple_light, R.drawable.widget_badge_purple_light,
                    R.drawable.widget_line_purple_light),
            new ScheduleTheme("amber_light", "Тёплая светлая", Category.LIGHT,
                    0xFF754A0A, 0xFFB87819, 0xFFFCEFD5,
                    0xFFFFFBF2, 0xFFFFFFFA, 0xFF281F16, 0xFF695B48, 0xFFEBDBBE,
                    0xFF855210, 0xFFC48424,
                    0xFFFFF6E5, 0xFFE2C38C, 0xFFFCEDCC, 0xFFD3A95E, 0xFF754A0A,
                    R.drawable.widget_root_amber_light, R.drawable.widget_badge_amber_light,
                    R.drawable.widget_line_amber_light),
            new ScheduleTheme("red_light", "Красная светлая", Category.LIGHT,
                    0xFF960014, 0xFFDC0023, 0xFFFFE0E2,
                    0xFFFFF6F7, 0xFFFFFFFF, 0xFF2A1216, 0xFF6F3E44, 0xFFEFBEC3,
                    0xFFA00016, 0xFFE61430,
                    0xFFFFEEF0, 0xFFE896A0, 0xFFFFDCE0, 0xFFDA5564, 0xFF960014,
                    R.drawable.widget_root_red_light, R.drawable.widget_badge_red_light,
                    R.drawable.widget_line_red_light),
            new ScheduleTheme("teal_light", "Бирюзовая светлая", Category.LIGHT,
                    0xFF006970, 0xFF0096A0, 0xFFDAF5F6,
                    0xFFF6FCFC, 0xFFFFFFFF, 0xFF142628, 0xFF46676A, 0xFFC4E4E6,
                    0xFF006970, 0xFF00A6B0,
                    0xFFE8FAFA, 0xFF96D2D6, 0xFFD7F4F5, 0xFF70BEC4, 0xFF006970,
                    R.drawable.widget_root_teal_light, R.drawable.widget_badge_teal_light,
                    R.drawable.widget_line_teal_light),
            new ScheduleTheme("slate_light", "Графитовая светлая", Category.LIGHT,
                    0xFF435370, 0xFF64748B, 0xFFEBEFF6,
                    0xFFF8FAFC, 0xFFFFFFFF, 0xFF181F2A, 0xFF525E70, 0xFFD8DFEA,
                    0xFF3F4E6A, 0xFF6C7E98,
                    0xFFF2F6FB, 0xFFBCC7D8, 0xFFE8EEF7, 0xFF9FAEC6, 0xFF435370,
                    R.drawable.widget_root_slate_light, R.drawable.widget_badge_slate_light,
                    R.drawable.widget_line_slate_light),
            new ScheduleTheme("mono_light", "Чёрно-белая светлая", Category.LIGHT,
                    0xFF1E1E1E, 0xFF505050, 0xFFEBEBEB,
                    0xFFFAFAFA, 0xFFFFFFFF, 0xFF141414, 0xFF5E5E5E, 0xFFD2D2D2,
                    0xFF181818, 0xFF525252,
                    0xFFF6F6F6, 0xFFC4C4C4, 0xFFE8E8E8, 0xFFAAAAAA, 0xFF191919,
                    R.drawable.widget_root_mono_light, R.drawable.widget_badge_mono_light,
                    R.drawable.widget_line_mono_light),
            new ScheduleTheme("material_light", "Material You светлая", Category.LIGHT,
                    0xFF404E60, 0xFF6750A4, 0xFFEADDFF,
                    0xFFFFFBFE, 0xFFFFFBFE, 0xFF1D1B20, 0xFF49454F, 0xFFCAC4D0,
                    0xFF6750A4, 0xFF7F67BE,
                    0xFFF6EDFF, 0xFFD0BCFF, 0xFFE8DEF8, 0xFFBEAED4, 0xFF4E3980,
                    R.drawable.widget_root_material_light, R.drawable.widget_badge_material_light,
                    R.drawable.widget_line_material_light),
            new ScheduleTheme("rose_light", "Роза · светлая", Category.LIGHT,
                    0xFF8C295E, 0xFFB04077, 0xFFF9E0ED,
                    0xFFFDF6FA, 0xFFFFFFFF, 0xFF381A2C, 0xFF715364, 0xFFECD4E1,
                    0xFF75234C, 0xFFAC3B72,
                    0xFFFCF0F6, 0xFFDCA8C5, 0xFFF8DBEB, 0xFFD495B7, 0xFF8C295E,
                    R.drawable.widget_root_rose_light, R.drawable.widget_badge_rose_light,
                    R.drawable.widget_line_rose_light),
            new ScheduleTheme("olive_light", "Фисташка · светлая", Category.LIGHT,
                    0xFF4D6121, 0xFF657C32, 0xFFECF1D6,
                    0xFFF9FAF1, 0xFFFFFFF8, 0xFF2B311C, 0xFF5E6745, 0xFFDCE3C1,
                    0xFF415320, 0xFF5F742D,
                    0xFFF3F5E5, 0xFFBDCA91, 0xFFEAF0D3, 0xFFA8B873, 0xFF4D6121,
                    R.drawable.widget_root_olive_light, R.drawable.widget_badge_olive_light,
                    R.drawable.widget_line_olive_light),
            new ScheduleTheme("indigo_light", "Индиго · светлая", Category.LIGHT,
                    0xFF3E4289, 0xFF5458A8, 0xFFE9E9FC,
                    0xFFF7F7FF, 0xFFFFFFFF, 0xFF232346, 0xFF595C78, 0xFFDCDDF0,
                    0xFF393D81, 0xFF6468BA,
                    0xFFF0EFFE, 0xFFAEB3E2, 0xFFE5E7FA, 0xFFA1A9DA, 0xFF3E4289,
                    R.drawable.widget_root_indigo_light, R.drawable.widget_badge_indigo_light,
                    R.drawable.widget_line_indigo_light),
            new ScheduleTheme("green_dark", "Зелёная тёмная", Category.DARK,
                    0xFFBEEFCA, 0xFF5BD67E, 0xFF1F3026,
                    0xFF111612, 0xFF1C221E, 0xFFECF2EB, 0xFFB9C5BB, 0xFF3B463D,
                    0xFF123C21, 0xFF246034,
                    0xFF253028, 0xFF4B6952, 0xFF1F3A28, 0xFF4E8158, 0xFFDCFFE2,
                    R.drawable.widget_root_green_dark, R.drawable.widget_badge_green_dark,
                    R.drawable.widget_line_green_dark),
            new ScheduleTheme("blue_dark", "Синяя тёмная", Category.DARK,
                    0xFFBEDEFF, 0xFF5098E2, 0xFF182B3F,
                    0xFF0E131B, 0xFF19202A, 0xFFEAF0F7, 0xFFB2BFCD, 0xFF374658,
                    0xFF133256, 0xFF245B94,
                    0xFF1D2A39, 0xFF466A91, 0xFF18334E, 0xFF4E80B4, 0xFFDCEFFF,
                    R.drawable.widget_root_blue_dark, R.drawable.widget_badge_blue_dark,
                    R.drawable.widget_line_blue_dark),
            new ScheduleTheme("purple_dark", "Фиолетовая тёмная", Category.DARK,
                    0xFFE2CDFF, 0xFFA67AE8, 0xFF2D223F,
                    0xFF14111A, 0xFF1F1A27, 0xFFF2EEF7, 0xFFC6BBD3, 0xFF483B58,
                    0xFF392259, 0xFF5D3D8C,
                    0xFF272032, 0xFF67518B, 0xFF322448, 0xFF805DB2, 0xFFF2E7FF,
                    R.drawable.widget_root_purple_dark, R.drawable.widget_badge_purple_dark,
                    R.drawable.widget_line_purple_dark),
            new ScheduleTheme("amber_dark", "Тёплая тёмная", Category.DARK,
                    0xFFFFDC96, 0xFFDD972D, 0xFF3A2B18,
                    0xFF17130E, 0xFF231D16, 0xFFF8F1E6, 0xFFCFC1AB, 0xFF4E3F2B,
                    0xFF4E310D, 0xFF845316,
                    0xFF2A2218, 0xFF805F2F, 0xFF3D2B16, 0xFFA0702C, 0xFFFFECBE,
                    R.drawable.widget_root_amber_dark, R.drawable.widget_badge_amber_dark,
                    R.drawable.widget_line_amber_dark),
            new ScheduleTheme("red_dark", "Красная тёмная", Category.DARK,
                    0xFFFFCDD2, 0xFFFF2D4B, 0xFF4A141C,
                    0xFF16080B, 0xFF221014, 0xFFFFF0F2, 0xFFDEB1B8, 0xFF692832,
                    0xFF5F0012, 0xFFAA0A23,
                    0xFF2E1419, 0xFF912D3C, 0xFF4C141E, 0xFFC8324B, 0xFFFFDAE0,
                    R.drawable.widget_root_red_dark, R.drawable.widget_badge_red_dark,
                    R.drawable.widget_line_red_dark),
            new ScheduleTheme("teal_dark", "Бирюзовая тёмная", Category.DARK,
                    0xFFB3F5F7, 0xFF33C7CF, 0xFF19373A,
                    0xFF0A1517, 0xFF142225, 0xFFE8F8F9, 0xFFAECDD0, 0xFF325256,
                    0xFF00464C, 0xFF007E87,
                    0xFF182D30, 0xFF3D797F, 0xFF143D42, 0xFF3A97A0, 0xFFD5FFFF,
                    R.drawable.widget_root_teal_dark, R.drawable.widget_badge_teal_dark,
                    R.drawable.widget_line_teal_dark),
            new ScheduleTheme("slate_dark", "Графитовая тёмная", Category.DARK,
                    0xFFE0E9F7, 0xFF94A3B8, 0xFF232B38,
                    0xFF0B0F16, 0xFF161C27, 0xFFEEF2F8, 0xFFB4BFCF, 0xFF3B465A,
                    0xFF1E283A, 0xFF435370,
                    0xFF1D2532, 0xFF4F5E79, 0xFF283244, 0xFF667896, 0xFFEBF2FC,
                    R.drawable.widget_root_slate_dark, R.drawable.widget_badge_slate_dark,
                    R.drawable.widget_line_slate_dark),
            new ScheduleTheme("mono_dark", "Чёрно-белая тёмная", Category.DARK,
                    0xFFF5F5F5, 0xFFB4B4B4, 0xFF2A2A2A,
                    0xFF080808, 0xFF181818, 0xFFF5F5F5, 0xFFB2B2B2, 0xFF444444,
                    0xFF0F0F0F, 0xFF3E3E3E,
                    0xFF232323, 0xFF5C5C5C, 0xFF323232, 0xFF787878, 0xFFFAFAFA,
                    R.drawable.widget_root_mono_dark, R.drawable.widget_badge_mono_dark,
                    R.drawable.widget_line_mono_dark),
            new ScheduleTheme("material_dark", "Material You тёмная", Category.DARK,
                    0xFFE8DEF8, 0xFFD0BCFF, 0xFF2F283A,
                    0xFF141218, 0xFF211F26, 0xFFE6E1E5, 0xFFCAC4D0, 0xFF49454F,
                    0xFF4F378B, 0xFF6750A4,
                    0xFF26222D, 0xFF605870, 0xFF362D44, 0xFF8070A0, 0xFFEADDFF,
                    R.drawable.widget_root_material_dark, R.drawable.widget_badge_material_dark,
                    R.drawable.widget_line_material_dark),
            new ScheduleTheme("rose_dark", "Роза · тёмная", Category.DARK,
                    0xFFFFC3E3, 0xFFDF6EA7, 0xFF412536,
                    0xFF21151D, 0xFF30202A, 0xFFFFF0F8, 0xFFE4BBCF, 0xFF654253,
                    0xFF46213A, 0xFF773354,
                    0xFF39212F, 0xFF996786, 0xFF4A233B, 0xFFB77298, 0xFFFFC8E5,
                    R.drawable.widget_root_rose_dark, R.drawable.widget_badge_rose_dark,
                    R.drawable.widget_line_rose_dark),
            new ScheduleTheme("olive_dark", "Фисташка · тёмная", Category.DARK,
                    0xFFE3F3AB, 0xFFAAC55D, 0xFF303921,
                    0xFF161B12, 0xFF23291C, 0xFFF3F6E4, 0xFFC6D1AA, 0xFF495739,
                    0xFF313D1C, 0xFF4F6529,
                    0xFF2C3623, 0xFF687B49, 0xFF374421, 0xFF81945E, 0xFFEAF7BE,
                    R.drawable.widget_root_olive_dark, R.drawable.widget_badge_olive_dark,
                    R.drawable.widget_line_olive_dark),
            new ScheduleTheme("indigo_dark", "Индиго · тёмная", Category.DARK,
                    0xFFCCCEFF, 0xFF9BA4FF, 0xFF2D3056,
                    0xFF151725, 0xFF21233A, 0xFFF5F4FF, 0xFFC7C9E8, 0xFF474D78,
                    0xFF252851, 0xFF474B8C,
                    0xFF282C47, 0xFF686FAD, 0xFF343960, 0xFF7882CB, 0xFFE0E0FF,
                    R.drawable.widget_root_indigo_dark, R.drawable.widget_badge_indigo_dark,
                    R.drawable.widget_line_indigo_dark),
            new ScheduleTheme("amoled_green", "AMOLED зелёная", Category.AMOLED,
                    0xFFD2FFDE, 0xFF42F587, 0xFF00160A,
                    0xFF000000, 0xFF070908, 0xFFF8FFFA, 0xFFB2CDB9, 0xFF14301E,
                    0xFF001208, 0xFF003619,
                    0xFF00160A, 0xFF236E3C, 0xFF00200F, 0xFF309650, 0xFFD2FFDE,
                    R.drawable.widget_root_amoled_green, R.drawable.widget_badge_amoled_green,
                    R.drawable.widget_line_amoled_green),
            new ScheduleTheme("amoled_blue", "AMOLED синяя", Category.AMOLED,
                    0xFFD5EBFF, 0xFF369EFF, 0xFF000E1E,
                    0xFF000000, 0xFF07080A, 0xFFF4FAFF, 0xFFAEC3D7, 0xFF142A46,
                    0xFF000C1C, 0xFF002E58,
                    0xFF001226, 0xFF235C96, 0xFF001934, 0xFF3780D2, 0xFFDCF0FF,
                    R.drawable.widget_root_amoled_blue, R.drawable.widget_badge_amoled_blue,
                    R.drawable.widget_line_amoled_blue),
            new ScheduleTheme("amoled_purple", "AMOLED фиолетовая", Category.AMOLED,
                    0xFFEEDCFF, 0xFFB861FF, 0xFF160020,
                    0xFF000000, 0xFF09070B, 0xFFFCF6FF, 0xFFCCB4DC, 0xFF37194C,
                    0xFF180028, 0xFF4A146E,
                    0xFF190026, 0xFF703696, 0xFF220034, 0xFF9146CD, 0xFFF2E0FF,
                    R.drawable.widget_root_amoled_purple, R.drawable.widget_badge_amoled_purple,
                    R.drawable.widget_line_amoled_purple),
            new ScheduleTheme("amoled_red", "AMOLED красная", Category.AMOLED,
                    0xFFFFDAE0, 0xFFFF2A4A, 0xFF220006,
                    0xFF000000, 0xFF0A0607, 0xFFFFF7F8, 0xFFDEB0B8, 0xFF48141E,
                    0xFF280008, 0xFF700016,
                    0xFF230008, 0xFF8C2637, 0xFF36000D, 0xFFC82D46, 0xFFFFDEE4,
                    R.drawable.widget_root_amoled_red, R.drawable.widget_badge_amoled_red,
                    R.drawable.widget_line_amoled_red),
            new ScheduleTheme("amoled_teal", "AMOLED бирюзовая", Category.AMOLED,
                    0xFFCDFFFF, 0xFF22E6DC, 0xFF001919,
                    0xFF000000, 0xFF05090A, 0xFFF0FFFF, 0xFFAAD2D2, 0xFF124444,
                    0xFF00191C, 0xFF00585A,
                    0xFF001E20, 0xFF248282, 0xFF002D2F, 0xFF2DB4B2, 0xFFD2FFFF,
                    R.drawable.widget_root_amoled_teal, R.drawable.widget_badge_amoled_teal,
                    R.drawable.widget_line_amoled_teal),
            new ScheduleTheme("amoled_orange", "AMOLED оранжевая", Category.AMOLED,
                    0xFFFFECCD, 0xFFFF9C23, 0xFF200F00,
                    0xFF000000, 0xFF0A0805, 0xFFFFFAF4, 0xFFDCC3A5, 0xFF4B2A0A,
                    0xFF230F00, 0xFF703A00,
                    0xFF261200, 0xFF914E10, 0xFF371900, 0xFFCD7018, 0xFFFFEBCD,
                    R.drawable.widget_root_amoled_orange, R.drawable.widget_badge_amoled_orange,
                    R.drawable.widget_line_amoled_orange),
            new ScheduleTheme("amoled_amber", "AMOLED тёплая", Category.AMOLED,
                    0xFFFFE9A7, 0xFFFFCD67, 0xFF231A08,
                    0xFF000000, 0xFF0C0904, 0xFFFFF8E8, 0xFFD6C69F, 0xFF59451D,
                    0xFF100B01, 0xFF3F2B09,
                    0xFF241A08, 0xFF826328, 0xFF302208, 0xFFA78439, 0xFFFFEABB,
                    R.drawable.widget_root_amoled_amber, R.drawable.widget_badge_amoled_amber,
                    R.drawable.widget_line_amoled_amber),
            new ScheduleTheme("amoled_slate", "AMOLED графитовая", Category.AMOLED,
                    0xFFD9E7FF, 0xFF9AACC9, 0xFF151D29,
                    0xFF000000, 0xFF080B10, 0xFFF3F7FD, 0xFFB2C0D4, 0xFF39495F,
                    0xFF090E18, 0xFF253651,
                    0xFF151D29, 0xFF546985, 0xFF1D2A3D, 0xFF7086A5, 0xFFE2EDFF,
                    R.drawable.widget_root_amoled_slate, R.drawable.widget_badge_amoled_slate,
                    R.drawable.widget_line_amoled_slate),
            new ScheduleTheme("amoled_mono", "AMOLED чёрно-белая", Category.AMOLED,
                    0xFFFFFFFF, 0xFF737373, 0xFF222222,
                    0xFF000000, 0xFF0A0A0A, 0xFFFAFAFA, 0xFFBABABA, 0xFF404040,
                    0xFF080808, 0xFF262626,
                    0xFF181818, 0xFF555555, 0xFF222222, 0xFF737373, 0xFFF0F0F0,
                    R.drawable.widget_root_amoled_mono, R.drawable.widget_badge_amoled_mono,
                    R.drawable.widget_line_amoled_mono),
            new ScheduleTheme("amoled_material", "AMOLED Material You", Category.AMOLED,
                    0xFFEADDFF, 0xFFCDB6FF, 0xFF1F172C,
                    0xFF000000, 0xFF09070E, 0xFFF2ECFA, 0xFFC9BCD7, 0xFF49395D,
                    0xFF120D1B, 0xFF302449,
                    0xFF1F172C, 0xFF6D538B, 0xFF291E3A, 0xFF886DB0, 0xFFF0E3FF,
                    R.drawable.widget_root_amoled_material, R.drawable.widget_badge_amoled_material,
                    R.drawable.widget_line_amoled_material),
            new ScheduleTheme("amoled_rose", "AMOLED роза", Category.AMOLED,
                    0xFFFFC6E5, 0xFFEC79B0, 0xFF240D1B,
                    0xFF000000, 0xFF0C060A, 0xFFFFF2FA, 0xFFE0B8CE, 0xFF592D44,
                    0xFF160611, 0xFF491A35,
                    0xFF240D1B, 0xFF8A4467, 0xFF361328, 0xFFB45D8C, 0xFFFFD6ED,
                    R.drawable.widget_root_amoled_rose, R.drawable.widget_badge_amoled_rose,
                    R.drawable.widget_line_amoled_rose),
            new ScheduleTheme("amoled_olive", "AMOLED фисташка", Category.AMOLED,
                    0xFFE5F4AE, 0xFFB7D574, 0xFF1B210E,
                    0xFF000000, 0xFF080A04, 0xFFF4F9E7, 0xFFC6D5AB, 0xFF45542D,
                    0xFF0A1005, 0xFF303E18,
                    0xFF1B210E, 0xFF667E36, 0xFF273315, 0xFF859D50, 0xFFEDFAC6,
                    R.drawable.widget_root_amoled_olive, R.drawable.widget_badge_amoled_olive,
                    R.drawable.widget_line_amoled_olive),
            new ScheduleTheme("amoled_indigo", "AMOLED индиго", Category.AMOLED,
                    0xFFDBDDFF, 0xFFAAB0FF, 0xFF161936,
                    0xFF000000, 0xFF080911, 0xFFF3F2FF, 0xFFC5C6E8, 0xFF3D436A,
                    0xFF0B0D20, 0xFF292E61,
                    0xFF161936, 0xFF6066AB, 0xFF22264B, 0xFF7C84D2, 0xFFE7E8FF,
                    R.drawable.widget_root_amoled_indigo, R.drawable.widget_badge_amoled_indigo,
                    R.drawable.widget_line_amoled_indigo),
            new ScheduleTheme("amoled_lime", "AMOLED лайм", Category.AMOLED,
                    0xFFE9FFAC, 0xFFBFFC58, 0xFF1B2508,
                    0xFF000000, 0xFF080B04, 0xFFF8FFE8, 0xFFC9D6A8, 0xFF3D5422,
                    0xFF101C05, 0xFF384B13,
                    0xFF141D0A, 0xFF627B30, 0xFF27360E, 0xFF8DA34C, 0xFFEFFFBA,
                    R.drawable.widget_root_amoled_lime, R.drawable.widget_badge_amoled_lime,
                    R.drawable.widget_line_amoled_lime),
            new ScheduleTheme("amoled_ice", "AMOLED лёд", Category.AMOLED,
                    0xFFDDF6FF, 0xFFA8DEED, 0xFF11242D,
                    0xFF000000, 0xFF070C10, 0xFFF1FAFF, 0xFFBDD6DF, 0xFF34525E,
                    0xFF0B1A23, 0xFF304B5C,
                    0xFF0E2028, 0xFF4A7183, 0xFF172D39, 0xFF6497AA, 0xFFE0F7FF,
                    R.drawable.widget_root_amoled_ice, R.drawable.widget_badge_amoled_ice,
                    R.drawable.widget_line_amoled_ice)
    ));

    final String id;
    final String name;
    final Category category;
    final int accentText;
    final int primary;
    final int accentSurface;
    final int background;
    final int surface;
    final int text;
    final int muted;
    final int border;
    final int headerStart;
    final int headerEnd;
    final int roomBackground;
    final int roomBorder;
    final int buildingBackground;
    final int buildingBorder;
    final int buildingText;
    final int widgetRoot;
    final int widgetBadge;
    final int widgetRow;

    private ScheduleTheme(String id, String name, Category category,
                          int accentText, int primary, int accentSurface,
                          int background, int surface, int text, int muted, int border,
                          int headerStart, int headerEnd,
                          int roomBackground, int roomBorder, int buildingBackground, int buildingBorder, int buildingText,
                          int widgetRoot, int widgetBadge, int widgetRow) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.accentText = accentText;
        this.primary = ensureWhiteText(primary, 4.5);
        this.accentSurface = accentSurface;
        this.background = background;
        this.surface = surface;
        this.text = text;
        this.muted = muted;
        this.border = border;
        this.headerStart = ensureWhiteText(headerStart, 5.0);
        this.headerEnd = ensureWhiteText(headerEnd, 5.0);
        this.roomBackground = roomBackground;
        this.roomBorder = roomBorder;
        this.buildingBackground = buildingBackground;
        this.buildingBorder = buildingBorder;
        this.buildingText = buildingText;
        this.widgetRoot = widgetRoot;
        this.widgetBadge = widgetBadge;
        this.widgetRow = widgetRow;
    }

    static ScheduleTheme find(String id) {
        for (ScheduleTheme theme : ALL) {
            if (theme.id.equals(id)) return theme;
        }
        return ALL.get(0);
    }

    static int categorySize(Category category) {
        int count = 0;
        for (ScheduleTheme theme : ALL) {
            if (theme.category == category) count++;
        }
        return count;
    }

    boolean isDark() {
        return category != Category.LIGHT;
    }

    private static int ensureWhiteText(int color, double contrast) {
        double maxLuminance = 1.05 / contrast - 0.05;
        if (luminance(color) <= maxLuminance) return color;

        int low = 0;
        int high = 255;
        while (high - low > 1) {
            int middle = (low + high) / 2;
            if (luminance(scaleColor(color, middle)) <= maxLuminance) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return scaleColor(color, low);
    }

    private static int scaleColor(int color, int scale) {
        return Color.rgb(Color.red(color) * scale / 255, Color.green(color) * scale / 255,
                Color.blue(color) * scale / 255);
    }

    private static double luminance(int color) {
        return 0.2126 * linear(Color.red(color)) + 0.7152 * linear(Color.green(color))
                + 0.0722 * linear(Color.blue(color));
    }

    private static double linear(int component) {
        double channel = component / 255.0;
        return channel <= 0.04045 ? channel / 12.92 : Math.pow((channel + 0.055) / 1.055, 2.4);
    }
}
