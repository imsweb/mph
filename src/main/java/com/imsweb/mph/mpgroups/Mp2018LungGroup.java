/*
 * Copyright (C) 2018 Information Management Services, Inc.
 */
package com.imsweb.mph.mpgroups;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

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
import com.imsweb.mph.mprules.MpRuleInvasiveAfterInsituLessThan60Days;
import com.imsweb.mph.mprules.MpRuleLaterality;
import com.imsweb.mph.mprules.MpRuleNoCriteriaSatisfied;
import com.imsweb.mph.mprules.MpRulePrimarySite;
import com.imsweb.mph.mprules.MpRuleYearsApart;

public class Mp2018LungGroup extends MphGroup {

    // Lung Multiple Primary Rules
    // C340-C343, C348, C349
    // (Excludes lymphoma and leukemia M9590 - M9992 and Kaposi sarcoma M9140)
    public Mp2018LungGroup() {
        super(MphConstants.STR_2018_AND_LATER_LUNG, MphConstants.SOLID_TUMOR_2018_LUNG, "C340-C343, C348, C349", null, null,
                "9590-9993, 9140", "2-3,6", "2018-9999");

        // Rule M4 Abstract multiple primaries when there are separate, non-contiguous tumors in sites with ICD-O site codes that differ at the second CXxx and/or third character CxXx.
        MphRule rule = new MpRulePrimarySite(MphConstants.SOLID_TUMOR_2018_LUNG, "M4");
        rule.setQuestion("Are there separate, non-contiguous tumors in sites with ICD-O site codes that differ at the second (CXxx) and/or third (CxXx) character?");
        rule.setReason("Abstract multiple primaries when there are separate, non-contiguous tumors in sites with ICD-O site codes that differ at the second CXxx and/or third character CxXx.");
        rule.getNotes().add("When codes differ at the second or third characters, the tumors are in different primary sites.");
        _rules.add(rule);

        // Rule M5 Abstract multiple primaries when the patient has a subsequent tumor diagnosed more than three years after the original diagnosis or the most recent recurrence.
        rule = new MpRuleYearsApart(MphConstants.SOLID_TUMOR_2018_LUNG, "M5", 3);
        rule.setQuestion("Was a subsequent tumor diagnosed more than three years after the original diagnosis or the most recent recurrence?");
        rule.setReason("Abstract multiple primaries when the patient has a subsequent tumor diagnosed more than three years after the original diagnosis or the most recent recurrence.");
        rule.getNotes().add("This rule only applies if the patient did not have persistent, progressive, or stable disease preceding the subsequent tumor.");
        rule.getNotes().add("When there is no information available about disease progression, persistence, or recurrence, assume there is none and apply this rule.");
        rule.getNotes().add(
                "Start the time interval from the date of the most recent recurrence. If there was no recurrence, or it is unknown/not documented whether there was one, use the date of diagnosis.");
        _rules.add(rule);

        // Rule M6 Abstract multiple primaries when there is at least one tumor with neuroendocrine carcinoma or subtype/variant of neuroendocrine carcinoma or neuroendocrine tumor or subtype/variant of neuroendocrine tumor and there is another tumor with non-small cell carcinoma subtypes/variant.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_LUNG, "M6") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                //If there is any of NET or NEC (NET/NEC=8246, 8045, 8041, 8240, 8249) AND there is NSCLC (NSCLC=8010, or any histology in tables 2 and 3 EXCEPT 8246, 8045, 8041, 8240, 8249, 8800, 9043, 9042, 9137, 8842, 9041, 9040)
                List<String> neuroendocrine = Arrays.asList("8246", "8045", "8041", "8240", "8249");
                List<String> others = new ArrayList<>();
                others.add("8010");
                others.addAll(MphConstants.LUNG_2018_TABLE2.stream().map(s -> s.substring(0, 4)).collect(Collectors.toList()));
                others.addAll(MphConstants.LUNG_2018_TABLE3_ROWS.keySet().stream().map(s -> s.substring(0, 4)).collect(Collectors.toList()));
                others.addAll(MphConstants.LUNG_2018_TABLE3_ROWS.values().stream().map(s -> s.substring(0, 4)).collect(Collectors.toList()));
                others.removeAll(Arrays.asList("8246", "8045", "8041", "8240", "8249", "8800", "9043", "9042", "9137", "8842", "9041", "9040"));
                if (GroupUtility.differentCategory(i1.getHistology(), i2.getHistology(), neuroendocrine, others))
                    result.setFinalResult(MpResult.MULTIPLE_PRIMARIES);
                return result;
            }
        };
        rule.setQuestion("Is there at least one neuroendocrine carcinoma or neuroendocrine tumor (including subtypes/variants) and another tumor with a non-small cell carcinoma subtype/variant?");
        rule.setReason("Abstract multiple primaries when there is:\n" +
                "  - At least one tumor with:\n" +
                "    - neuroendocrine carcinoma or subtype/variant of neuroendocrine carcinoma OR\n" +
                "    - neuroendocrine tumor or subtype/variant of neuroendocrine tumor\n" +
                "  - AND there is another tumor with non-small cell carcinoma subtypes/variants");
        rule.getNotes().add("See note before Table 3 for the definition of non-small cell carcinoma.");
        rule.getNotes().add("It is irrelevant whether the tumors are in the ipsilateral (same) lung or are bilateral (both lungs).");
        _rules.add(rule);

        // Rule M7 Abstract multiple primaries when separate/non-contiguous tumors are two or more different subtypes/variants in Column 2, Table 3 in the Site-group Instructions.  Timing is irrelevant.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_LUNG, "M7") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String h1 = i1.getHistology();
                String icd1 = i1.getIcdCode();
                String h2 = i2.getHistology();
                String icd2 = i2.getIcdCode();
                String subtype1 = MphConstants.LUNG_2018_TABLE3_SUBTYPES.containsKey(h1) ? MphConstants.LUNG_2018_TABLE3_SUBTYPES.get(h1) : MphConstants.LUNG_2018_TABLE3_SUBTYPES.get(icd1);
                String subtype2 = MphConstants.LUNG_2018_TABLE3_SUBTYPES.containsKey(h2) ? MphConstants.LUNG_2018_TABLE3_SUBTYPES.get(h2) : MphConstants.LUNG_2018_TABLE3_SUBTYPES.get(icd2);
                if (subtype1 != null && subtype2 != null && !subtype1.equals(subtype2))
                    result.setFinalResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);
                return result;
            }
        };
        rule.setQuestion("Are separate/non-contiguous tumors two or more different subtypes/variants in Column 2, Table 3 in the Site-group Instructions?");
        rule.setReason("Separate/non-contiguous tumors that are two or more different subtypes/variants in Column 2, Table 3 in the Site-group Instructions are multiple primaries.");
        rule.getNotes().add("Timing is irrelevant.");
        rule.getNotes().add("The tumors may be subtypes/variants of the same or different NOS histologies.");
        rule.getNotes().add(
                "  - Same NOS: Colloid adenocarcinoma 8480/3 and lepidic adenocarcinoma 8250/3 are both subtypes of adenocarcinoma NOS 8140/3 but are distinctly different histologies. Abstract multiple primaries.");
        rule.getNotes().add(
                "  - Different NOS: Keratinizing squamous cell carcinoma 8071/3 is a subtype of squamous cell carcinoma NOS 8070; Lepidic adenocarcinoma 8250/3 is a subtype of adenocarcinoma 8140/3. They are distinctly different histologies. Abstract multiple primaries.");
        rule.getNotes().add(
                "The tumors may be different behaviors: Acinar adenocarcinoma 8551/3 and mucinous carcinoma, in situ 8253/2 are both subtypes of adenocarcinoma NOS 8140/3 but are distinctly different histologies. Abstract multiple primaries.");
        _rules.add(rule);

        // Rule M8 Abstract a single primary when synchronous, separate/non-contiguous tumors in the same lung are on the same row in Table 3 in the Site-group Instructions.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_LUNG, "M8") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String h1 = i1.getHistology();
                String icd1 = i1.getIcdCode();
                String h2 = i2.getHistology();
                String icd2 = i2.getIcdCode();
                String row1 = MphConstants.LUNG_2018_TABLE3_ROWS.containsKey(h1) ? MphConstants.LUNG_2018_TABLE3_ROWS.get(h1) : MphConstants.LUNG_2018_TABLE3_ROWS.get(icd1);
                if (row1 == null && (MphConstants.LUNG_2018_TABLE2.contains(h1) || MphConstants.LUNG_2018_TABLE2.contains(icd1)))
                    row1 = "table2";
                String row2 = MphConstants.LUNG_2018_TABLE3_ROWS.containsKey(h2) ? MphConstants.LUNG_2018_TABLE3_ROWS.get(h2) : MphConstants.LUNG_2018_TABLE3_ROWS.get(icd2);
                if (row2 == null && (MphConstants.LUNG_2018_TABLE2.contains(h2) || MphConstants.LUNG_2018_TABLE2.contains(icd2)))
                    row2 = "table2";
                if (!GroupUtility.sameHistologies(icd1, icd2) && (row1 == null || row2 == null)) {
                    result.setFinalResult(MpResult.QUESTIONABLE);
                    result.setMessageNotInTable(this.getStep(), this.getGroupName(), row1, row2, icd1, icd2);
                }
                else if (GroupUtility.sameHistologies(icd1, icd2) || (row1 != null && row1.equals(row2) && !"table2".equals(row1))) {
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
                    else if (GroupUtility.areSameSide(i1.getLaterality(), i2.getLaterality()))
                        result.setFinalResult(MpResult.SINGLE_PRIMARY);
                }

                return result;
            }
        };
        rule.setQuestion("Are synchronous, separate/non-contiguous tumors in the same lung on the same row in Table 3 in the Site-group Instructions?");
        rule.setReason("Synchronous separate/non-contiguous tumors in the same lung on the same row in Table 3 in the Site-group Instructions are a single primary.");
        rule.getNotes().add("Tumors must be in the same lung.");
        rule.getNotes().add("The same row means the tumors are:");
        rule.getNotes().add("  - The same histology (same four-digit ICD-O code) OR");
        rule.getNotes().add("  - One is the preferred term and the other is a synonym for the preferred term (indented under the preferred term) OR");
        rule.getNotes().add("  - An NOS and the other is a subtype/variant of that NOS");
        _rules.add(rule);

        // Rule M9 Abstract multiple primaries when separate/non-contiguous tumors are on different rows in Table 3 in the Site-group Instructions or a combination code in Table 2 and a code from Table 3
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_LUNG, "M9") {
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
                String row1 = MphConstants.LUNG_2018_TABLE3_ROWS.containsKey(h1) ? MphConstants.LUNG_2018_TABLE3_ROWS.get(h1) : MphConstants.LUNG_2018_TABLE3_ROWS.get(icd1);
                if (row1 == null && (MphConstants.LUNG_2018_TABLE2.contains(h1) || MphConstants.LUNG_2018_TABLE2.contains(icd1)))
                    row1 = "table2";
                String row2 = MphConstants.LUNG_2018_TABLE3_ROWS.containsKey(h2) ? MphConstants.LUNG_2018_TABLE3_ROWS.get(h2) : MphConstants.LUNG_2018_TABLE3_ROWS.get(icd2);
                if (row2 == null && (MphConstants.LUNG_2018_TABLE2.contains(h2) || MphConstants.LUNG_2018_TABLE2.contains(icd2)))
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
                "Separate/non-contiguous tumors on different rows in Table 3 in the Site-group Instructions or a combination code in Table 2 and a code from Table 3 are multiple primaries.");
        rule.getNotes().add("Timing is irrelevant. Tumors may be synchronous or non-synchronous.");
        rule.getNotes().add("Each row in the table is a distinctly different histology.");
        rule.getNotes().add("  - Histologies can be in any column; however, the histologies must be on different rows.");
        rule.getExamples().add(
                "In 2018, the patient has non-mucinous adenocarcinoma 8140/3. Patient returns in 2019 with large cell carcinoma 8012/3. These histologies are on different rows in Table 3. Abstract two primaries.");
        rule.getExamples().add(
                "In 2017, patient had epithelial-myoepithelial carcinoma 8562 (combination code from Table 2). In 2020, the patient returned with a myoepithelial carcinoma 8982 in the same lung (histology from Table 3). Abstract two primaries.");
        _rules.add(rule);

        // Rule M10 Abstract a single primary when there are simultaneous multiple tumors:
        // - In both lungs (multiple in right and multiple in left) OR
        // - In the same lung OR
        // - Single tumor in one lung; multiple tumors in contralateral lung
        // Real requirements (1/25/2019):
        // For records within 60 days of each other, return SINGLE PRIMARY if:
        // 1. both records have laterality=1 OR both records have laterality=2
        // 2. one record has laterality = 4 and the other record has laterality = 1, 2 or 3

        // ABH 2/12/19: Squish #81230 -
        // If Two tumors are within 60 days, proceed, otherwise skip this rule.
        //   If both are laterality=1 or both are laterality=2 return SINGLE_PRIMARY,
        //   otherwise return QUESTIONABLE.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_LUNG, "M10") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String lat1 = i1.getLaterality();
                String lat2 = i2.getLaterality();
                int sixtyDaysApart = GroupUtility.verifyDaysApart(i1, i2, 60);
                //If they are not simultaneous, skip
                if (MphConstants.DATE_VERIFY_APART == sixtyDaysApart)
                    return result;
                else if (!MphConstants.BOTH.equals(lat1) && !MphConstants.BOTH.equals(lat2) && !GroupUtility.validPairedSiteLaterality(lat1, lat2)) {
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
                else if (MphConstants.BOTH.equals(lat1) || MphConstants.BOTH.equals(lat2) || GroupUtility.areSameSide(lat1, lat2))
                    result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);
                else {
                    result.setFinalResult(MphUtils.MpResult.QUESTIONABLE);
                    result.setMessage("Unable to apply Rule " + this.getStep() + " of " + this.getGroupName() + ". Unknown if multiple tumors exist.");
                }

                return result;
            }
        };
        rule.setQuestion("Are there simultaneous multiple tumors in any of the following combinations?\n" +
                "  - In both lungs (multiple in right and multiple in left) OR\n" +
                "  - In the same lung OR\n" +
                "  - Single tumor in one lung; multiple tumors in contralateral lung");
        rule.setReason("Abstract a single primary when there are simultaneous multiple tumors:\n" +
                "  - In both lungs (multiple in right and multiple in left) OR\n" +
                "  - In the same lung OR\n" +
                "  - Single tumor in one lung; multiple tumors in contralateral lung");
        rule.getNotes().add("EXCEPTION: Do not apply this rule if:");
        rule.getNotes().add("  - Pathology from a biopsy or resection proves tumors are different histologies (see previous rule)");
        rule.getNotes().add(
                "  - Attending, oncologist, or pulmonologist state unequivocally that the tumors are different primaries. Unequivocal means that no ambiguous terms are used in the statement. Terms which are on the \"ambiguous terms\" list cannot be used to prove different primaries.");
        rule.getNotes().add("Tumors may be combinations of:");
        rule.getNotes().add("  - In situ and invasive OR");
        rule.getNotes().add("  - NOS and subtype/variant (See Table 3 in the Site-group Instructions)");
        rule.getNotes().add("  - Cancer NOS 8000 or carcinoma NOS 8010 and any other histology");
        rule.getNotes().add("Examples of NOS and subtypes/variants include:");
        rule.getNotes().add("  - Adenocarcinoma 8140 and a subtype/variant of adenocarcinoma");
        rule.getNotes().add("  - Squamous cell carcinoma 8070 and a subtype/variant of squamous cell carcinoma");
        rule.getNotes().add("  - NSCLC 8010 and a subtype/variant of NSCLC");
        rule.getNotes().add("  - Carcinoma NOS 8010 and adenocarcinoma");
        rule.getNotes().add(
                "When there are multiple tumors in one or both lungs, the physician usually biopsies only one mass/tumor. They treat the patient based on that single biopsy, assuming all of the masses/tumors are the same histology.");
        rule.getNotes().add(
                "Multiple tumors in the same lung, or both lungs, or single tumor in one lung and multiple tumors in the contralateral lung must be diagnosed simultaneously (same time) to apply this rule.");
        _rules.add(rule);

        // Rule M11 Abstract a single primary when an in situ tumor is diagnosed after an invasive tumor AND tumors occur in the same lung.
        rule = new MpRuleInsituAfterInvasiveSameSide(MphConstants.SOLID_TUMOR_2018_LUNG, "M11");
        rule.setQuestion("Was an in situ tumor diagnosed after an invasive tumor AND tumors occur in the same lung?");
        rule.setReason("Abstract a single primary (the invasive) when an in situ tumor is diagnosed after an invasive tumor AND tumors occur in the same lung.");
        rule.getNotes().add("The rules are hierarchical. Only use this rule when none of the previous rules apply.");
        rule.getNotes().add("The tumors may be an NOS and a subtype/variant of that NOS. See Table 3 in the Site-group Instructions for listings of NOS and subtype/variants.");
        _rules.add(rule);

        // Rule M12 Abstract multiple primaries when there is a single tumor in each lung (one tumor in the right lung and one tumor in the left lung).
        rule = new MpRuleLaterality(MphConstants.SOLID_TUMOR_2018_LUNG, "M12");
        rule.setQuestion("Is there a single tumor in each lung?");
        rule.setReason("A single tumor in each lung is multiple primaries.");
        rule.getNotes().add("The only exception is when there is proof that one tumor is metastatic. Proof is any one of the following:");
        rule.getNotes().add("  - Tissue from both tumors is compared and the pathologic diagnosis definitively says one tumor is metastatic");
        rule.getNotes().add("  - Managing PAPP states unequivocally that the tumor in the contralateral lung is metastatic");
        rule.getNotes().add(
                "    - Unequivocal means that no ambiguous terms are used in the statement. Terms which are on the \"ambiguous terms\" list make the statement equivocal (cannot be used to prove metastases)");
        rule.getNotes().add(
                "Lung metastases usually present as multiple tumors/masses. A single tumor in each lung is unlikely to be a single primary (e.g. metastatic to the contralateral lung).");
        rule.getNotes().add("The term \"bilateral\" is not a synonym for a single primary. It is simply a statement that there are tumors in both lungs.");
        rule.getNotes().add("Lymph node involvement is recorded in staging criteria.");
        rule.getNotes().add("Tumors do not need to be diagnosed at the same time (do not need to be simultaneous or synchronous).");
        _rules.add(rule);

        // Rule M13 Abstract a single primary (the invasive) when an invasive tumor is diagnosed less than or equal to 60 days after an in situ tumor in the same lung.
        rule = new MpRuleInvasiveAfterInsituLessThan60Days(MphConstants.SOLID_TUMOR_2018_LUNG, "M13");
        rule.setQuestion("Was an invasive tumor diagnosed less than or equal to 60 days after an in situ tumor in the same lung?");
        rule.setReason("Abstract a single primary (the invasive) when an invasive tumor is diagnosed less than or equal to 60 days after an in situ tumor in the same lung.");
        rule.getNotes().add("The rules are hierarchical. Only use this rule when none of the previous rules apply.");
        rule.getNotes().add("The tumors may be an NOS and a subtype/variant of that NOS. See Table 3 in the Site-group Instructions for listings of NOS and subtype/variants.");
        rule.getNotes().add("When the case has been abstracted, change behavior code on original abstract from /2 to /3. Do not change date of diagnosis.");
        rule.getNotes().add("If the case has already been submitted to the central registry, report all changes.");
        _rules.add(rule);

        // Rule M14 Abstract multiple primaries when an invasive tumor occurs more than 60 days after an in situ tumor in the same lung.
        rule = new MpRuleInvasiveAfterInsituGreaterThan60Days(MphConstants.SOLID_TUMOR_2018_LUNG, "M14");
        rule.setQuestion("Was an invasive tumor diagnosed more than 60 days after an in situ tumor in the same lung?");
        rule.setReason("Abstract multiple primaries when an invasive tumor occurs more than 60 days after an in situ tumor in the same lung.");
        rule.getNotes().add("The rules are hierarchical. Only use this rule when none of the previous rules apply.");
        rule.getNotes().add("Abstract both the invasive and in situ tumors.");
        _rules.add(rule);

        // Rule M15 Abstract a single primary when none of the previous rules apply.
        rule = new MpRuleNoCriteriaSatisfied(MphConstants.SOLID_TUMOR_2018_LUNG, "M15");
        rule.setReason("Abstract a single primary when none of the previous rules apply.");
        rule.getNotes().add("Use this rule as a last resort. Please confirm that you have not overlooked an applicable rule.");
        _rules.add(rule);
    }
}

