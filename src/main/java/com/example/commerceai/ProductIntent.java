package com.example.commerceai;
import java.math.BigDecimal;
import java.util.List;
record ProductIntent(String intent, String category, BigDecimal budget,
                     List<String> mustHave, String clarifyingQuestion) {}
