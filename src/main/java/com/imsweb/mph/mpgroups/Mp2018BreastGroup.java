/*
 * Copyright (C) 2018 Information Management Services, Inc.
 */
package com.imsweb.mph.mpgroups;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.imsweb.mph.MphConstants;
import com.imsweb.mph.MphGroup;
import com.imsweb.mph.MphInput;
import com.imsweb.mph.MphRule;
import com.imsweb.mph.MphUtils;
import com.imsweb.mph.MphUtils.MpResult;
import com.imsweb.mph.RuleExecutionContext;
import com.imsweb.mph.internal.TempRuleResult;
import com.imsweb.mph.mprules.MpRuleInsituAfterInvasiveSameSide;
import com.imsweb.mph.mprules.MpRuleInvasiveAfterInsituGreaterThan60Days;
import com.imsweb.mph.mprules.MpRuleInvasiveAfterInsituLessThan60DaysSameSide;
import com.imsweb.mph.mprules.MpRuleLaterality;
import com.imsweb.mph.mprules.MpRuleNoCriteriaSatisfied;
import com.imsweb.mph.mprules.MpRulePrimarySite;
import com.imsweb.mph.mprules.MpRuleYearsApart;

public class Mp2018BreastGroup extends MphGroup {

    // Breast Multiple Primary Rules - Text
    // C500-C506, C508-C509
    // (Excludes lymphoma and leukemia M9590 - M9992 and Kaposi sarcoma M9140)
    public Mp2018BreastGroup() {
        super(MphConstants.STR_2018_AND_LATER_BREAST, MphConstants.SOLID_TUMOR_2018_BREAST, "C500-C506, C508-C509", null, null,
                "9590-9993, 9140", "2-4,6", "2018-9999");

        // Rule M5 Abstract multiple primaries when there are separate, non-contiguous tumors in sites with ICD-O site codes that differ at the second (CXxx) and/or third characters (CxXx).
        MphRule rule = new MpRulePrimarySite(MphConstants.SOLID_TUMOR_2018_BREAST, "M5");
        rule.setQuestion("Are there separate, non-contiguous tumors in sites with ICD-O site codes that differ at the second (CXxx) and/or third (CxXx) character?");
        rule.setReason("Abstract multiple primaries when there are separate, non-contiguous tumors in sites with ICD-O site codes that differ at the second (CXxx) and/or third characters (CxXx).");
        rule.getNotes().add(
                "Tumors with site codes that differ at the second or third character are in different primary sites; for example, a breast tumor C50x and a colon tumor C18x differ at the second and third character.");
        rule.getNotes().add(
                "This rule does not include metastases. Metastatic tumors are not used to determine multiple primaries; for example, liver metastases from the breast cancer would not be counted as a second primary.");
        _rules.add(rule);

        // Rule M6 Abstract multiple primaries when the patient has a subsequent tumor diagnosed more than five years after the original diagnosis or the most recent recurrence.
        rule = new MpRuleYearsApart(MphConstants.SOLID_TUMOR_2018_BREAST, "M6", 5);
        rule.setQuestion("Was a subsequent tumor diagnosed more than five years after the original diagnosis or the most recent recurrence?");
        rule.setReason("Abstract multiple primaries when the patient has a subsequent tumor diagnosed more than five years after the original diagnosis or the most recent recurrence.");
        rule.getNotes().add("This rule only applies if the patient did not have persistent, progressive, or stable disease preceding the subsequent tumor.");
        rule.getNotes().add("When there is no information available about disease progression, persistence, or recurrence, assume there is none and apply this rule.");
        rule.getNotes().add(
                "Start the time interval from the date of the most recent recurrence. If there was no recurrence, or it is unknown/not documented whether there was one, use the date of diagnosis.");
        rule.getNotes().add("When a total mastectomy was done and a subsequent tumor is identified in the remaining chest wall, muscle, or skin, this is a recurrence and not a new primary.");
        _rules.add(rule);

        // Rule M7 Abstract a single primary when there is inflammatory carcinoma in:
        // - Multiple quadrants of same breast OR
        // - Bilateral breasts
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_BREAST, "M7") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                if (MphConstants.MALIGNANT.equals(i1.getBehavior()) && MphConstants.MALIGNANT.equals(i2.getBehavior()) && MphConstants.INFLAMMATORY_CARCINOMA.equals(i1.getHistology())
                        && MphConstants.INFLAMMATORY_CARCINOMA.equals(i2.getHistology()))
                    result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);
                return result;
            }
        };
        rule.setQuestion("Is there inflammatory carcinoma in multiple quadrants of the same breast or in bilateral breasts?");
        rule.setReason("Inflammatory carcinoma in multiple quadrants of the same breast or in bilateral breasts is a single primary.");
        _rules.add(rule);

        // Rule M8 Abstract multiple primaries when there is bilateral breast cancer (both right and left breast).
        rule = new MpRuleLaterality(MphConstants.SOLID_TUMOR_2018_BREAST, "M8");
        rule.setQuestion("Is there bilateral breast cancer (both right and left breast)?");
        rule.setReason("Abstract multiple primaries when there is bilateral breast cancer (both right and left breast).");
        rule.getNotes().add(
                "Managing PAPP statement of \"bilateral breast cancer\" should not be interpreted as meaning a single primary. The term is not used consistently. The literal definition of bilateral is \"cancer in both breasts\".");
        rule.getNotes().add("The histologies within each breast may be the same or different.");
        _rules.add(rule);

        /*Suzanne Adams confirmed that we are skipping M9 and M10

        // Rule M9 Abstract a single primary when the diagnosis is Paget disease with synchronous underlying in situ or invasive carcinoma NST (duct/ductal) or subtypes of duct.
        rule = new MphRule(MphConstants.MP_2018_BREAST_GROUP_NAME, "M9") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext  context) {
                TempRuleResult result = new TempRuleResult();
                String icd1 = i1.getIcdCode();
                String icd2 = i2.getIcdCode();
                if (Arrays.asList("8541/3", "8543/2", "8543/3").containsAll(Arrays.asList(icd1, icd2))) {
                    int sixtyDaysApart = GroupUtility.verifyDaysApart(i1, i2, 60);
                    if (-1 == sixtyDaysApart) {
                        result.setPotentialResult(MphUtils.MpResult.QUESTIONABLE);
                        result.setMessage("Unable to apply Rule " + this.getStep() + " of " + this.getGroupName() + ". There is not enough diagnosis date information.");
                    }
                    else if (0 == sixtyDaysApart)
                        result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);
                }
                return result;
            }
        };
        rule.setQuestion("Is there Paget disease with synchronous underlying in situ or invasive carcinoma NST (duct/ductal) or a subtype of duct?");
        rule.setReason("Abstract a single primary when the diagnosis is Paget disease with synchronous underlying in situ or invasive carcinoma NST (duct/ductal) or subtypes of duct.");
        rule.getNotes().add("If the underlying tumor is any histology other than duct or subtypes of duct, continue through the rules.");
        _rules.add(rule);

        //Rule M10 Abstract multiple primaries when the diagnosis is Paget disease with underlying tumor which is NOT duct.
        rule = new MphRule(MphConstants.MP_2018_BREAST_GROUP_NAME, "M10") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext  context) {
                TempRuleResult result = new TempRuleResult();
                String icd1 = i1.getIcdCode();
                String icd2 = i2.getIcdCode();
                if ((Arrays.asList("8541/3", "8543/2", "8543/3").contains(icd1) || Arrays.asList("8541/3", "8543/2", "8543/3").contains(icd2)) && !Arrays.asList("8541/3", "8543/2", "8543/3")
                        .containsAll(Arrays.asList(icd1, icd2)))
                    result.setFinalResult(MpResult.MULTIPLE_PRIMARIES);
                return result;
            }
        };
        rule.setQuestion("Is there Paget disease with an underlying tumor that is not duct?");
        rule.setReason("Abstract multiple primaries when the diagnosis is Paget disease with underlying tumor which is NOT duct.");
        rule.getExamples().add("Paget disease of the nipple with underlying lobular carcinoma are multiple primaries.");
        _rules.add(rule); */

        //Rule M11 - Abstract a single primary when the following occurs in the same breast:
        //- DCIS (8500/2) before or after a diagnosis of:
        //        - Any in situ combination code that includes ductal (8522/2, 8543/2)
        //- Invasive carcinoma NST/duct (8500/3) before or after a diagnosis of:
        //        - Any invasive combination code that includes ductal (8522/3, 8523/3, 8541/3, 8543/3)
        //- LCIS (8520/2, 8519/2) before or after a diagnosis of:
        //        - Any in situ combination code that includes lobular (8522/2, 8524/2)
        //- Invasive lobular (8520/3) before or after a diagnosis of:
        //        - Any invasive combination code that includes lobular (8522/3, 8524/3)
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_BREAST, "M11") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String icd1 = i1.getIcdCode();
                String icd2 = i2.getIcdCode();
                List<String> dcis = Collections.singletonList("8500/2");
                List<String> insituDuctal = Arrays.asList("8522/2", "8543/2");
                List<String> invasiveCarcinoma = Collections.singletonList("8500/3");
                List<String> invasiveDuctal = Arrays.asList("8522/3", "8523/3", "8541/3", "8543/3");
                List<String> lcis = Arrays.asList("8520/2", "8519/2");
                List<String> insituLobular = Arrays.asList("8522/2", "8524/2");
                List<String> invasiveLobular = Collections.singletonList("8520/3");
                List<String> anyInvasiveLobular = Arrays.asList("8522/3", "8524/3");
                if (GroupUtility.differentCategory(icd1, icd2, dcis, insituDuctal) || GroupUtility.differentCategory(icd1, icd2, invasiveCarcinoma, invasiveDuctal) || GroupUtility.differentCategory(
                        icd1, icd2, lcis, insituLobular) || GroupUtility.differentCategory(icd1, icd2, invasiveLobular, anyInvasiveLobular))
                    result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);
                return result;
            }
        };
        rule.setQuestion("Does the following occur in the same breast?\n" +
                "- DCIS before or after a diagnosis of:\n" +
                "       - Any in situ combination code that includes ductal\n" +
                "- Invasive carcinoma NST/duct before or after a diagnosis of:\n" +
                "       - Any invasive combination code that includes ductal\n" +
                "- LCIS before or after a diagnosis of:\n" +
                "       - Any in situ combination code that includes lobular\n" +
                "- Invasive lobular before or after a diagnosis of:\n" +
                "       - Any invasive combination code that includes lobular");
        rule.setReason("Abstract a single primary when the following occurs in the same breast:\n" +
                "- DCIS before or after a diagnosis of:\n" +
                "       - Any in situ combination code that includes ductal\n" +
                "- Invasive carcinoma NST/duct before or after a diagnosis of:\n" +
                "       - Any invasive combination code that includes ductal\n" +
                "- LCIS before or after a diagnosis of:\n" +
                "       - Any in situ combination code that includes lobular\n" +
                "- Invasive lobular before or after a diagnosis of:\n" +
                "       - Any invasive combination code that includes lobular");
        rule.getNotes().add("See Table 2 for combination codes.");
        _rules.add(rule);

        // Rule M12 Abstract multiple primaries when separate/non-contiguous tumors are two or more different subtypes/variants in Column 2 of Table 3 in the Site-group Instructions. Timing is irrelevant.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_BREAST, "M12") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String h1 = i1.getHistology();
                String icd1 = i1.getIcdCode();
                String h2 = i2.getHistology();
                String icd2 = i2.getIcdCode();
                String subtype1 = MphConstants.BREAST_2018_TABLE3_SUBTYPES.containsKey(h1) ? MphConstants.BREAST_2018_TABLE3_SUBTYPES.get(h1) : MphConstants.BREAST_2018_TABLE3_SUBTYPES.get(icd1);
                String subtype2 = MphConstants.BREAST_2018_TABLE3_SUBTYPES.containsKey(h2) ? MphConstants.BREAST_2018_TABLE3_SUBTYPES.get(h2) : MphConstants.BREAST_2018_TABLE3_SUBTYPES.get(icd2);
                if (subtype1 != null && subtype2 != null && !subtype1.contains(subtype2) && !subtype2.contains(subtype1))
                    result.setFinalResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);
                return result;
            }
        };
        rule.setQuestion("Are separate/non-contiguous tumors two or more different subtypes/variants in Column 2, Table 3 in the Site-group Instructions?");
        rule.setReason("Separate/non-contiguous tumors that are two or more different subtypes/variants in Column 2 of Table 3 in the Site-group Instructions are multiple primaries.");
        rule.getNotes().add("Timing is irrelevant.");
        rule.getNotes().add("The tumors may be subtypes/variants of the same or different NOS histologies.");
        rule.getNotes().add(
                "  - Same NOS: Encapsulated papillary carcinoma with invasion 8504/3 and solid papillary carcinoma with invasion 8509/3 are both subtypes of invasive papillary carcinoma 8503/3 but are distinctly different histologies. Abstract multiple primaries.");
        rule.getNotes().add(
                "  - Different NOS: Encapsulated papillary carcinoma 8504/2 is a subtype/variant of in situ papillary carcinoma 8503/2. Pleomorphic lobular carcinoma in situ 8519/2 is a subtype/variant of lobular carcinoma in situ 8520/2. They are distinctly different histologies. Abstract multiple primaries.");
        _rules.add(rule);

        // Rule M13 Abstract a single primary when synchronous, separate/non-contiguous tumors are on the same row in Table 3 in the Site-group Instructions.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_BREAST, "M13") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String h1 = i1.getHistology();
                String icd1 = i1.getIcdCode();
                String h2 = i2.getHistology();
                String icd2 = i2.getIcdCode();
                String row1 = MphConstants.BREAST_2018_TABLE3_ROWS.containsKey(h1) ? MphConstants.BREAST_2018_TABLE3_ROWS.get(h1) : MphConstants.BREAST_2018_TABLE3_ROWS.get(icd1);
                String row2 = MphConstants.BREAST_2018_TABLE3_ROWS.containsKey(h2) ? MphConstants.BREAST_2018_TABLE3_ROWS.get(h2) : MphConstants.BREAST_2018_TABLE3_ROWS.get(icd2);
                if (GroupUtility.sameHistologies(icd1, icd2) || (row1 != null && row1.equals(row2))) {
                    int sixtyDaysApart = GroupUtility.verifyDaysApart(i1, i2, 60);
                    if (MphConstants.DATE_VERIFY_UNKNOWN == sixtyDaysApart) {
                        result.setPotentialResult(MphUtils.MpResult.SINGLE_PRIMARY);
                        result.setMessageUnknownDiagnosisDate(this.getStep(), this.getGroupName());
                    }
                    else if (MphConstants.DATE_VERIFY_WITHIN == sixtyDaysApart)
                        result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);
                }
                return result;
            }
        };
        rule.setQuestion("Are synchronous, separate/non-contiguous tumors on the same row in Table 3 in the Site-group Instructions?");
        rule.setReason("Synchronous, separate/non-contiguous tumors on the same row in Table 3 in the Site-group Instructions are a single primary.");
        rule.getNotes().add("The same row means the tumors are:");
        rule.getNotes().add("  - The same histology (same four-digit ICD-O code) OR");
        rule.getNotes().add("  - One is the preferred term and the other is a synonym for the preferred term (indented under the preferred term) OR");
        rule.getNotes().add("  - An NOS and the other is a subtype/variant of that NOS OR");
        rule.getNotes().add("  - A subtype/variant with an indented subtype/variant");
        _rules.add(rule);

        // Rule M14 Abstract multiple primaries when separate/non-contiguous tumors are on different rows in Table 3 in the Site-group Instructions or a combination code in Table 2 and a code from Table 3
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_BREAST, "M14") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String h1 = i1.getHistology();
                String icd1 = i1.getIcdCode();
                String h2 = i2.getHistology();
                String icd2 = i2.getIcdCode();
                //If they are same code, no need to check if they are in different rows.
                if (GroupUtility.sameHistologies(icd1, icd2))
                    return result;
                String row1 = MphConstants.BREAST_2018_TABLE3_ROWS.containsKey(h1) ? MphConstants.BREAST_2018_TABLE3_ROWS.get(h1) : MphConstants.BREAST_2018_TABLE3_ROWS.get(icd1);
                if (row1 == null && (MphConstants.BREAST_2018_TABLE2.contains(h1) || MphConstants.BREAST_2018_TABLE2.contains(icd1)))
                    row1 = "table2";
                String row2 = MphConstants.BREAST_2018_TABLE3_ROWS.containsKey(h2) ? MphConstants.BREAST_2018_TABLE3_ROWS.get(h2) : MphConstants.BREAST_2018_TABLE3_ROWS.get(icd2);
                if (row2 == null && (MphConstants.BREAST_2018_TABLE2.contains(h2) || MphConstants.BREAST_2018_TABLE2.contains(icd2)))
                    row2 = "table2";
                if (row1 == null || row2 == null) {
                    result.setFinalResult(MpResult.QUESTIONABLE);
                    result.setMessageNotInTable(this.getStep(), this.getGroupName(), row1, row2, icd1, icd2);
                }
                else if (!row1.equals(row2))
                    result.setFinalResult(MpResult.MULTIPLE_PRIMARIES);
                return result;
            }
        };
        rule.setQuestion("Are separate/non-contiguous tumors on different rows in Table 3 in the Site-group Instructions or a combination code in Table 2 and a code from Table 3?");
        rule.setReason(
                "Separate/non-contiguous tumors on different rows in Table 3 or a combination code in Table 2 and a code from Table 3 in the Site-group Instructions are multiple primaries.");
        rule.getNotes().add("Timing is irrelevant. Tumors may be synchronous or non-synchronous.");
        rule.getNotes().add("Each row in the table is a distinctly different histology.");
        rule.getNotes().add("  - Histologies can be in any column; however, the histologies must be on different rows.");
        rule.getExamples().add("Paget disease of the nipple with underlying lobular are multiple primaries. Paget and lobular are on different rows in Table 3.");
        rule.getExamples().add(
                "Two tumors in the right breast. One tumor is invasive mixed duct and lobular 8522/3 (combination code from Table 2) and the second tumor is tubular 8211/3 (histology from Table 3). Abstract two primaries: 8522/3 and 8211/3.");
        _rules.add(rule);

        // Rule M15 Abstract a single primary (the invasive) when an in situ tumor is diagnosed after an invasive tumor in the same breast.
        rule = new MpRuleInsituAfterInvasiveSameSide(MphConstants.SOLID_TUMOR_2018_BREAST, "M15");
        rule.setQuestion("Was an in situ tumor diagnosed after an invasive tumor in the same breast?");
        rule.setReason("Abstract a single primary (the invasive) when an in situ tumor is diagnosed after an invasive tumor in the same breast.");
        rule.getNotes().add("The rules are hierarchical. Only use this rule when none of the previous rules apply.");
        rule.getNotes().add("The tumors may be an NOS and a subtype/variant of that NOS. See Table 3 in the Site-group Instructions for listings of NOS and subtype/variants.");
        _rules.add(rule);

        // Rule M16 Abstract a single primary (the invasive) when an invasive tumor is diagnosed less than or equal to 60 days after an in situ tumor in the same breast.
        rule = new MpRuleInvasiveAfterInsituLessThan60DaysSameSide(MphConstants.SOLID_TUMOR_2018_BREAST, "M16");
        rule.setQuestion("Was an invasive tumor diagnosed less than or equal to 60 days after an in situ tumor in the same breast?");
        rule.setReason("Abstract a single primary (the invasive) when an invasive tumor is diagnosed less than or equal to 60 days after an in situ tumor in the same breast.");
        rule.getNotes().add("The rules are hierarchical. Only use this rule when none of the previous rules apply.");
        rule.getNotes().add("The tumors may be an NOS and a subtype/variant of that NOS. See Table 3 in the Site-group Instructions for listings of NOS and subtype/variants.");
        rule.getNotes().add("When the case has been abstracted, change behavior code on original abstract from /2 to /3. Do not change date of diagnosis.");
        rule.getNotes().add("If the case has already been submitted to the central registry, report all changes.");
        _rules.add(rule);

        // Rule M17 Abstract multiple primaries when an invasive tumor occurs more than 60 days after an in situ tumor in the same breast.
        rule = new MpRuleInvasiveAfterInsituGreaterThan60Days(MphConstants.SOLID_TUMOR_2018_BREAST, "M17");
        rule.setQuestion("Was an invasive tumor diagnosed more than 60 days after an in situ tumor in the same breast?");
        rule.setReason("Abstract multiple primaries when an invasive tumor occurs more than 60 days after an in situ tumor in the same breast.");
        rule.getNotes().add("The rules are hierarchical. Only use this rule when none of the previous rules apply.");
        rule.getNotes().add("Abstract both the invasive and in situ tumors.");
        _rules.add(rule);

        // Rule M18 Abstract a single primary when none of the previous rules apply.
        rule = new MpRuleNoCriteriaSatisfied(MphConstants.SOLID_TUMOR_2018_BREAST, "M18");
        rule.setReason("Abstract a single primary when none of the previous rules apply.");
        rule.getNotes().add("Use this rule as a last resort. Please confirm that you have not overlooked an applicable rule.");
        rule.getExamples().add(
                "The first tumor is invasive carcinoma NST/ductal 8500/3 treated with lumpectomy and radiation. A year later, the patient is diagnosed with a new invasive carcinoma NST/ductal. Abstract a single primary: invasive carcinoma NST/ductal 8500/3.");
        _rules.add(rule);
    }
}
