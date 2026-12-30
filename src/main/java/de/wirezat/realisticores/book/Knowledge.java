package de.wirezat.realisticores.book;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * What the notes of a player prove.
 *
 * @param notes the notes
 * @param visibility what can be found in this world
 */
public record Knowledge(FieldNotes notes, Visibility visibility) {
    /**
     * Lists the deposits that can shed a set of grains.
     *
     * @param grains indicator ids
     * @param own id of the deposit the grains came from, which fits even while it is switched off
     * @return deposit ids, empty without grains
     */
    public Set<String> fits(Set<String> grains, String own) {
        Set<String> fitting = new HashSet<>();
        if (!grains.isEmpty()) {
            fitting.add(own);
            visibility.grains().forEach((deposit, shed) -> {
                if (shed.containsAll(grains)) {
                    fitting.add(deposit);
                }
            });
        }
        return fitting;
    }

    /**
     * Tells whether the player mined a block that proves a deposit.
     *
     * @param deposit deposit id
     * @return true with a find on any of its pages
     */
    public boolean found(String deposit) {
        return notes.pages().stream().anyMatch(page -> page.deposit().equals(deposit) && !page.finds().isEmpty());
    }

    /**
     * Tells whether the player holds evidence that points to a deposit alone.
     *
     * @param deposit deposit id
     * @return true with a survey map or unambiguous grains on any of its pages
     */
    public boolean hinted(String deposit) {
        return notes.pages().stream().filter(page -> page.deposit().equals(deposit))
                .anyMatch(page -> page.surveyed() || unambiguous(page));
    }

    /**
     * Finds the deposit the player can file a page under.
     *
     * @param page the page
     * @return deposit id, empty while the player cannot know it
     */
    public Optional<String> home(Page page) {
        boolean known = !page.finds().isEmpty() || page.surveyed() || found(page.deposit()) && unambiguous(page);
        return known ? Optional.of(page.deposit()) : Optional.empty();
    }

    /**
     * Tells whether the grains of a page fit its own deposit only.
     *
     * @param page the page
     * @return true if no other deposit sheds all of them, false without grains
     */
    private boolean unambiguous(Page page) {
        return fits(page.grains(), page.deposit()).size() == 1;
    }
}
