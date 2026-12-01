/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.country;

import java.util.List;

public final class Countries {
    public static final List<Country> ALL = List.of(
            new Country("ukraine", "Украина"),
            new Country("russia", "Россия"),
            new Country("usa", "США"),
            new Country("uk", "Великобритания"),
            new Country("germany", "Германия"),
            new Country("france", "Франция"),
            new Country("poland", "Польша"),
            new Country("china", "Китай"),
            new Country("japan", "Япония"),
            new Country("italy", "Италия"),
            new Country("spain", "Испания"),
            new Country("canada", "Канада"),
            new Country("turkey", "Турция"),
            new Country("israel", "Израиль"),
            new Country("belarus", "Беларусь"),
            new Country("kazakhstan", "Казахстан"),
            new Country("sweden", "Швеция"),
            new Country("finland", "Финляндия"),
            new Country("norway", "Норвегия"),
            new Country("denmark", "Дания"),
            new Country("netherlands", "Нидерланды"),
            new Country("brazil", "Бразилия"),
            new Country("india", "Индия"),
            new Country("lithuania", "Литва"),
            new Country("latvia", "Латвия"),
            new Country("estonia", "Эстония"),
            new Country("czechia", "Чехия"),
            new Country("georgia", "Грузия"),
            new Country("romania", "Румыния"),
            new Country("hungary", "Венгрия"),
            new Country("bulgaria", "Болгария"),
            new Country("austria", "Австрия"),
            new Country("switzerland", "Швейцария"),
            new Country("ireland", "Ирландия"));

    private Countries() {}

    public static Country get(String id) {
        for (Country c : ALL) if (c.id().equals(id)) return c;
        return null;
    }

    public static int indexOf(String id) {
        for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).id().equals(id)) return i;
        return 0;
    }

    public static Country shift(String id, int delta) {
        int n = ALL.size();
        return ALL.get(((indexOf(id) + delta) % n + n) % n);
    }
}
