package com.therapy.earsforyou.utils;

import com.therapy.earsforyou.enums.Generation;

import java.time.LocalDate;

public class GenerationCalculator {

        public static Generation determineGeneration(LocalDate dateOfBirth) {
            if (dateOfBirth == null) {
                return Generation.UNKNOWN;
            }

            int year = dateOfBirth.getYear();

            if (year >= 2025 && year <= 2039){
                return Generation.GENERATION_BETA;
            } else if (year >= 2013 && year <= 2014) {
                return Generation.GENERATION_ALPHA;
            } else if (year >= 1997 && year <= 2012) {
                return Generation.GEN_Z;
            } else if (year >= 1981 && year <= 1996) {
                return Generation.MILLENNIAL;
            } else if (year >= 1965 && year <= 1980) {
                return Generation.GENERATION_X;
            } else if (year >= 1946 && year <= 1964) {
                return Generation.BABY_BOOMERS;
            } else {
                return Generation.SILENT_GENERATION;
            }
        }
}
