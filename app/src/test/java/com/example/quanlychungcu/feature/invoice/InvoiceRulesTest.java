package com.example.quanlychungcu.feature.invoice;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertTrue;

public final class InvoiceRulesTest {

    @Test
    public void invoiceBlock_requiresAdminForCreateAndUpdate() throws IOException {
        String rules = readRules();
        String invoiceBlock = invoiceBlock(rules);

        assertTrue(invoiceBlock.contains("allow read: if isAdmin()"));
        assertTrue(invoiceBlock.contains("allow create: if isAdmin()"));
        assertTrue(invoiceBlock.contains("allow update: if isAdmin()"));
        assertTrue(invoiceBlock.contains("allow delete: if false"));
        assertTrue(invoiceBlock.contains("invoiceId == request.resource.data.apartmentId + '_' + request.resource.data.period"));
        assertTrue(invoiceBlock.contains("request.resource.data.status == 'UNPAID'"));
        assertTrue(invoiceBlock.contains("request.resource.data.status == 'PAID'"));
        assertTrue(invoiceBlock.contains(".hasOnly(['status', 'paidAt', 'paidBy', 'updatedAt'])"));
    }

    @Test
    public void invoiceBlock_enforcesResidentReadScopeAndAmountRules() throws IOException {
        String invoiceBlock = invoiceBlock(readRules());

        assertTrue(invoiceBlock.contains("isActiveResident() && resource.data.apartmentId == myApartmentId()"));
        assertTrue(invoiceBlock.contains("d.electricityVnd is int"));
        assertTrue(invoiceBlock.contains("d.waterVnd is int"));
        assertTrue(invoiceBlock.contains("d.serviceVnd is int"));
        assertTrue(invoiceBlock.contains("d.parkingVnd is int"));
        assertTrue(invoiceBlock.contains("d.totalVnd == d.electricityVnd + d.waterVnd + d.serviceVnd + d.parkingVnd"));
    }

    private String readRules() throws IOException {
        File projectRules = new File("../firestore.rules");
        if (!projectRules.exists()) {
            projectRules = new File("firestore.rules");
        }
        if (!projectRules.exists()) {
            throw new IOException("firestore.rules not found");
        }
        return new String(Files.readAllBytes(projectRules.toPath()), StandardCharsets.UTF_8);
    }

    private String invoiceBlock(String rules) {
        int begin = rules.indexOf("// ===== BEGIN invoices =====");
        int end = rules.indexOf("// ===== END invoices =====", begin);
        if (begin < 0 || end < 0) {
            throw new AssertionError("Invoice rules block not found");
        }
        return rules.substring(begin, end);
    }
}
