package com.foundhive.service;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Lesson 11: splits text into the words worth comparing. "My BLUE umbrella, with a wooden handle!"
 * becomes {blue, umbrella, wooden, handle}.
 */
final class Words {

    /** Little words that appear in every description, so they'd make everything "match". */
    private static final Set<String> IGNORED = Set.of(
            "the", "and", "with", "for", "has", "have", "had", "was", "were", "its", "his", "her", "their",
            "this", "that", "from", "lost", "found", "left", "near", "some", "one", "inside", "very", "small",
            "big", "large", "old", "new", "think", "maybe");

    private Words() {
    }

    static Set<String> significant(String... texts) {
        return Arrays.stream(texts)
                .filter(text -> text != null)
                .flatMap(text -> Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")))
                .filter(word -> word.length() >= 3 && !IGNORED.contains(word))
                .collect(Collectors.toSet());
    }

    /** How many words the two sets share: more shared words, more likely the same thing. */
    static int shared(Set<String> a, Set<String> b) {
        return (int) a.stream().filter(b::contains).count();
    }

    /** True if the two sets share at least one word. */
    static boolean overlap(Set<String> a, Set<String> b) {
        return a.stream().anyMatch(b::contains);
    }
}
