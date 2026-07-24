package com.catatDuit.app;

import com.catatDuit.app.data.repository.KategoriRepository;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit test untuk logika statis KategoriRepository yang tidak bergantung pada Android/Firebase.
 */
public class KategoriRepositoryTest {

    @Test
    public void getCategoryInitial_returnsFirstCharacter() {
        assertEquals("M", KategoriRepository.getCategoryInitial("Makanan"));
    }

    @Test
    public void getCategoryInitial_uppercases() {
        assertEquals("T", KategoriRepository.getCategoryInitial("transportasi"));
    }

    @Test
    public void getCategoryInitial_handlesNull() {
        assertEquals("L", KategoriRepository.getCategoryInitial(null));
    }

    @Test
    public void getCategoryInitial_handlesEmpty() {
        assertEquals("L", KategoriRepository.getCategoryInitial(""));
    }

    @Test
    public void getCategoryInitial_handlesWhitespaceOnly() {
        assertEquals("L", KategoriRepository.getCategoryInitial("   "));
    }

    @Test
    public void getCategoryInitial_handlesMultipleWords() {
        assertEquals("M", KategoriRepository.getCategoryInitial("Makanan & Minuman"));
    }
}
