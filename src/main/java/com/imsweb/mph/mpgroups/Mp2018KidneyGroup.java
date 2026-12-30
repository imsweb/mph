/*
 * Copyright (C) 2018 Information Management Services, Inc.
 */
package com.imsweb.mph.mpgroups;

import com.imsweb.mph.MphConstants;
import com.imsweb.mph.MphGroup;
import com.imsweb.mph.MphInput;
import com.imsweb.mph.MphRule;
import com.imsweb.mph.MphUtils;
import com.imsweb.mph.MphUtils.MpResult;
import com.imsweb.mph.RuleExecutionContext;
import com.imsweb.mph.internal.TempRuleResult;
import com.imsweb.mph.mprules.MpRuleDifferentRowInTable;
import com.imsweb.mph.mprules.MpRuleInsituAfterInvasiveSameSide;
import com.imsweb.mph.mprules.MpRuleInvasiveAfterInsituGreaterThan60Days;
import com.imsweb.mph.mprules.MpRuleInvasiveAfterInsituLessThan60DaysSameSide;
import com.imsweb.mph.mprules.MpRuleLaterality;
import com.imsweb.mph.mprules.MpRuleNoCriteriaSatisfied;
import com.imsweb.mph.mprules.MpRuleYearsApart;

public class Mp2018KidneyGroup extends MphGroup {

    // Kidney Multiple Primary Rules - Text
    // C649
    // (Excludes lymphoma and leukemia M9590 - M9992 and Kaposi sarcoma M9140)
    public Mp2018KidneyGroup() {
        super(MphConstants.STR_2018_AND_LATER_KIDNEY, MphConstants.SOLID_TUMOR_2018_KIDNEY, "C649", null, null,
                "9590-9993, 9140", "2-3,6", "2018-9999");

        // Rule M4 Abstract multiple primaries when multiple tumors are present in sites with ICD-O site codes that differ at the second (CXxx), third (CxXx) and/or fourth characters (CxxX).
        MphRule rule = new MphRule(MphConstants.SOLID_TUMOR_2018_KIDNEY, "M4") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                if (!i1.getPrimarySite().equals(i2.getPrimarySite()))
                    result.setFinalResult(MpResult.MULTIPLE_PRIMARIES);
                return result;
            }
        };
        rule.setQuestion("Are multiple tumors present in sites with ICD-O site codes that differ at the second (CXxx), third (CxXx) and/or fourth characters (CxxX)?");
        rule.setReason(
                "Abstract multiple primaries when multiple tumors are present in sites with ICD-O site codes that differ at the second (CXxx), third (CxXx) and/or fourth characters (CxxX).");
        rule.getNotes().add("When codes differ at the second, third, or fourth characters, the tumors are in different primary sites.");
        _rules.add(rule);

        // Rule M5 Abstract a single primary when there are bilateral nephroblastomas (previously called Wilms tumors).
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_KIDNEY, "M5") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                if (MphConstants.MALIGNANT.equals(i1.getBehavior()) && MphConstants.MALIGNANT.equals(i2.getBehavior()) &&
                        MphConstants.WILMS.equals(i1.getHistology()) && MphConstants.WILMS.equals(i2.getHistology()))
                    result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);
                return result;
            }
        };
        rule.setQuestion("Are there bilateral nephroblastomas (previously called Wilms tumors)?");
        rule.setReason("Bilateral nephroblastomas are a single primary.");
        rule.getNotes().add("Timing is irrelevant; the tumors may occur simultaneously OR the contralateral tumor may be diagnosed later (no time limit).");
        _rules.add(rule);

        // Rule M6 Abstract multiple primaries when there are tumors in both the right kidney and in the left kidney.
        rule = new MpRuleLaterality(MphConstants.SOLID_TUMOR_2018_KIDNEY, "M6");
        rule.setQuestion("Are there tumors in both the left and right kidney?");
        rule.setReason("Tumors in both the right kidney and in the left kidney are multiple primaries.");
        rule.getNotes().add("There may be:");
        rule.getNotes().add("  - A single tumor in each kidney");
        rule.getNotes().add("  - A single tumor in one kidney and multiple tumors in the contralateral kidney");
        rule.getNotes().add("  - Multiple tumors in both kidneys");
        rule.getNotes().add("The rules are hierarchical. Only use this rule when none of the previous rules apply.");
        _rules.add(rule);

        // Rule M7 Abstract multiple primaries when the patient has a subsequent tumor diagnosed more than three years after the original diagnosis or the most recent recurrence.
        rule = new MpRuleYearsApart(MphConstants.SOLID_TUMOR_2018_KIDNEY, "M7", 3);
        rule.setQuestion("Was a subsequent tumor diagnosed more than three years after the original diagnosis or the most recent recurrence?");
        rule.setReason("Abstract multiple primaries when the patient has a subsequent tumor diagnosed more than three years after the original diagnosis or the most recent recurrence.");
        rule.getNotes().add("This rule only applies if the patient did not have persistent, progressive, or stable disease preceding the subsequent tumor.");
        rule.getNotes().add("When there is no information available about disease progression, persistence, or recurrence, assume there is none and apply this rule.");
        rule.getNotes().add(
                "Start the time interval from the date of the most recent recurrence. If there was no recurrence, or it is unknown/not documented whether there was one, use the date of diagnosis.");
        _rules.add(rule);

        // Rule M8 Abstract multiple primaries when separate/non-contiguous tumors are two or more different subtypes/variants in Column 2, Table 1 in the Site-group Instructions.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_KIDNEY, "M8") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String h1 = i1.getHistology();
                String icd1 = i1.getIcdCode();
                String h2 = i2.getHistology();
                String icd2 = i2.getIcdCode();
                String subtype1 = MphConstants.KIDNEY_2018_TABLE1_SUBTYPES.containsKey(h1) ? MphConstants.KIDNEY_2018_TABLE1_SUBTYPES.get(h1) : MphConstants.KIDNEY_2018_TABLE1_SUBTYPES.get(icd1);
                String subtype2 = MphConstants.KIDNEY_2018_TABLE1_SUBTYPES.containsKey(h2) ? MphConstants.KIDNEY_2018_TABLE1_SUBTYPES.get(h2) : MphConstants.KIDNEY_2018_TABLE1_SUBTYPES.get(icd2);
                if (subtype1 != null && subtype2 != null && !subtype1.contains(subtype2) && !subtype2.contains(subtype1))
                    result.setFinalResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);
                return result;
            }
        };
        rule.setQuestion("Are separate/non-contiguous tumors two or more different subtypes/variants in Column 2, Table 1 in the Site-group Instructions?");
        rule.setReason("Abstract multiple primaries when separate/non-contiguous tumors are two or more different subtypes/variants in Column 2, Table 1 in the Site-group Instructions.");
        rule.getNotes().add("The tumors may be subtypes/variants of the same or different NOS histologies.");
        rule.getNotes().add(
                "  - Same NOS: Clear cell renal cell carcinoma (ccRCC) 8310/3 and papillary renal cell carcinoma 8260/3 are both subtypes of renal cell carcinoma NOS 8312/3 but are distinctly different histologies. Abstract multiple primaries.");
        rule.getNotes().add(
                "  - Different NOS: Pleomorphic rhabdomyosarcoma 8901/3 is a subtype/variant of rhabdomyosarcoma 8900/3; large cell neuroendocrine carcinoma 8013/3 is a subtype of neuroendocrine carcinoma 8246/3. They are distinctly different histologies. Abstract multiple primaries.");
        rule.getNotes().add("Abstract multiple primaries when you have any of the following combinations (all coded 8311):");
        rule.getNotes().add("  - ELOC (formerly TCEB1) mutated RCC");
        rule.getNotes().add("  - Eosinophilic solid and cystic RCC");
        rule.getNotes().add("  - Fumarate hydratase-deficient RCC");
        rule.getNotes().add("  - ALK-rearranged RCC");
        rule.getNotes().add("  - Hereditary leiomyomatosis and renal cell carcinoma-associated renal cell carcinoma (HLRCC)");
        rule.getNotes().add("  - MiT family translocation renal cell carcinoma");
        rule.getNotes().add("  - Succinate dehydrogenase-deficient renal cell carcinoma (SDHD)");
        rule.getNotes().add("  - t(6;11) RCC");
        rule.getNotes().add("  - TFE3-rearranged RCC");
        rule.getNotes().add("  - TFEB-altered RCC");
        rule.getNotes().add("  - Xp11 translocation RCC");
        _rules.add(rule);

        // Rule M9 Abstract a single primary when synchronous, separate/non-contiguous tumors are on the same row in Table 1 in the Site-group Instructions. Tumors must be in the same kidney.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_KIDNEY, "M9") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();

                String h1 = i1.getHistology();
                String icd1 = i1.getIcdCode();
                String h2 = i2.getHistology();
                String icd2 = i2.getIcdCode();
                String row1 = MphConstants.KIDNEY_2018_TABLE1_ROWS.containsKey(h1) ? MphConstants.KIDNEY_2018_TABLE1_ROWS.get(h1) : MphConstants.KIDNEY_2018_TABLE1_ROWS.get(icd1);
                String row2 = MphConstants.KIDNEY_2018_TABLE1_ROWS.containsKey(h2) ? MphConstants.KIDNEY_2018_TABLE1_ROWS.get(h2) : MphConstants.KIDNEY_2018_TABLE1_ROWS.get(icd2);
                if (!GroupUtility.sameHistologies(icd1, icd2) && (row1 == null || row2 == null)) {
                    result.setFinalResult(MpResult.QUESTIONABLE);
                    result.setMessageNotInTable(this.getStep(), this.getGroupName(), row1, row2, icd1, icd2);
                }
                else if (GroupUtility.sameHistologies(icd1, icd2) || row1.equals(row2)) {
                    int sixtyDaysApart = GroupUtility.verifyDaysApart(i1, i2, 60);
                    if (MphConstants.DATE_VERIFY_APART == sixtyDaysApart)
                        return result;
                    if (!GroupUtility.validPairedSiteLaterality(i1.getLaterality(), i2.getLaterality())) {
                        result.setPotentialResult(MpResult.SINGLE_PRIMARY);
                        if (MphConstants.DATE_VERIFY_UNKNOWN == sixtyDaysApart)
                            result.setMessageUnknownLatAndDate(this.getStep(), this.getGroupName());
                        else
                            result.setMessageUnknownLaterality(this.getStep(), this.getGroupName());

                    }
                    else if (MphConstants.DATE_VERIFY_UNKNOWN == sixtyDaysApart) {
                        result.setPotentialResult(MpResult.SINGLE_PRIMARY);
                        result.setMessageUnknownDiagnosisDate(this.getStep(), this.getGroupName());
                    }
                    else if (GroupUtility.areSameSide(i1.getLaterality(), i2.getLaterality())) {
                        if ("8311".equals(h1) && h1.equals(h2)) {
                            result.setFinalResult(MpResult.QUESTIONABLE);
                            result.setMessage("8311 can be abstracted as multiple primaries if you have any of the following combinations (all coded 8311):\n"
                                    + "- MiT family translocation renal cell carcinoma and Hereditary leiomyomatosis\n"
                                    + "- MiT family translocation renal cell carcinoma and Renal cell carcinoma-associated renal cell carcinoma\n"
                                    + "- MiT family translocation renal cell carcinoma and Succinate dehydrogenase-deficient renal cell carcinoma (SDHS)\n"
                                    + "- Hereditary leiomyomatosis and Succinate dehydrogenase-deficient renal cell carcinoma (SDHS)\n"
                                    + "- Renal cell carcinoma-associated renal cell carcinoma and Succinate dehydrogenase-deficient renal cell carcinoma (SDHS)");
                        }
                        else
                            result.setFinalResult(MpResult.SINGLE_PRIMARY);
                    }
                }

                return result;
            }
        };
        rule.setQuestion("Are synchronous, separate/non-contiguous tumors on the same row in Table 1 in the Site-group Instructions (Tumors must be in the same kidney)?");
        rule.setReason(
                "Synchronous, separate/non-contiguous tumors that are on the same row in Table 1 in the Site-group Instructions (Tumors must be in the same kidney), are a single primary.");
        rule.getNotes().add("The same row means the tumors are:");
        rule.getNotes().add("  - The same histology (same four-digit ICD-O code; see exception for 8311) OR");
        rule.getNotes().add("  - One is the preferred term and the other is a synonym for the preferred term (indented under the preferred term) OR");
        rule.getNotes().add("  - An NOS and the other is a subtype/variant of that NOS OR");
        rule.getNotes().add("  - A subtype/variant with an indented subtype/variant");
        _rules.add(rule);

        // Rule M10 Abstract multiple primaries when separate/non-contiguous tumors are on different rows in Table 1 in the Site-group Instructions.
        rule = new MpRuleDifferentRowInTable(MphConstants.SOLID_TUMOR_2018_KIDNEY, "M10", MphConstants.KIDNEY_2018_TABLE1_ROWS);
        rule.setQuestion("Are separate/non-contiguous tumors on different rows in Table 1 in the Site-group Instructions?");
        rule.setReason("Abstract multiple primaries when separate/non-contiguous tumors are on different rows in Table 1 in the Site-group Instructions.");
        rule.getNotes().add("Each row in the table is a distinctly different histology.");
        rule.getNotes().add("  - Histologies can be in any column; however, the histologies must be on different rows.");
        _rules.add(rule);

        // Rule M11 Abstract a single primary when there are multiple tumors that do not meet any of the above criteria.
        rule = new MpRuleNoCriteriaSatisfied(MphConstants.SOLID_TUMOR_2018_KIDNEY, "M11");
        rule.setReason("Abstract a single primary when none of the previous rules apply.");
        rule.getNotes().add("Use this rule as a last resort. Please confirm that you have not overlooked an applicable rule.");
        rule.getExamples().add(
                "Patient presents in 2018 with renal cell carcinoma in the right kidney. Patient has a history of a previous renal cell carcinoma in the right kidney diagnosed in 2016. This is a single primary because it is the same primary site and the same histology.");
        rule.getExamples().add(
                "Patient presents in 2020 with a clear cell renal cell carcinoma 8310/3 in the left kidney. The patient was diagnosed with renal cell carcinoma 8312/3 in 2018. This is a single primary because it is the same primary site and an NOS and subtype/variant of that NOS.");
        _rules.add(rule);
    }
}


