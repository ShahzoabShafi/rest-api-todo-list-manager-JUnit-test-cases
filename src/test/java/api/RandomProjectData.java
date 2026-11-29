package api;

import java.util.Random;

final class RandomProjectData {

    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz ";
    private static final long SEED = 4291L;
    private static final Random RANDOM = new Random(SEED);

    private RandomProjectData() {
    }

    static String title() {
        return "p" + text(4, 24);
    }

    static String description() {
        return text(0, 60);
    }

    static boolean completed() {
        return RANDOM.nextBoolean();
    }

    static boolean active() {
        return RANDOM.nextBoolean();
    }

    static String projectPayload() {
        return Payloads.project(title(), completed(), active(), description());
    }

    private static String text(int minLength, int maxLength) {
        int length = minLength + RANDOM.nextInt(maxLength - minLength + 1);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < length; i++) {
            text.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return text.toString();
    }
}
