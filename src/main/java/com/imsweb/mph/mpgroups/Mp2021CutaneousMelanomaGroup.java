/*
 * Copyright (C) 2013 Information Management Services, Inc.
 */
package com.imsweb.mph.mpgroups;

import java.util.Arrays;
import java.util.List;

import com.imsweb.mph.MphConstants;
import com.imsweb.mph.MphGroup;
import com.imsweb.mph.MphInput;
import com.imsweb.mph.MphRule;
import com.imsweb.mph.MphUtils;
import com.imsweb.mph.MphUtils.MpResult;
import com.imsweb.mph.RuleExecutionContext;
import com.imsweb.mph.internal.TempRuleResult;
import com.imsweb.mph.mprules.MpRuleNoCriteriaSatisfied;

public class Mp2021CutaneousMelanomaGroup extends MphGroup {

    public Mp2021CutaneousMelanomaGroup() {
        super(MphConstants.STR_2021_AND_LATER_CUTANEOUS_MELANOMA, MphConstants.SOLID_TUMOR_2021_CUTANEOUS_MELANOMA, "C440-C449", null, "8720-8780",
                null, "2-3,6", "2021-9999");

        //M4- Melanomas in sites with ICD-O-3 topography codes that are different at the second (C?xx), third (Cx?x) or fourth (C44?) character are multiple primaries.
        MphRule rule = new MphRule(MphConstants.SOLID_TUMOR_2021_CUTANEOUS_MELANOMA, "M4") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                if (i1.getPrimarySite().equals("C449") || i2.getPrimarySite().equals("C449")) {
                    result.setPotentialResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);
                    result.setMessage("Unable to apply Rule " + this.getStep() + " of " + this.getGroupName() + ". One of the sites is C449.");
                }
                else if (!i1.getPrimarySite().equals(i2.getPrimarySite()))
                    result.setFinalResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);

                return result;
            }
        };
        rule.setQuestion("Are there separate, non-contiguous melanomas in sites with ICD-O site codes that differ at the second (CXxx), third (CxXx) or fourth (C44X) character?");
        rule.setReason(
                "Abstract multiple primaries when there are separate, non-contiguous melanomas in sites with ICD-O site codes that differ at the second (CXxx), third (CxXx) or fourth (C44X) character.");
        rule.getNotes().add("This applies to a melanoma of unknown primary and a known cutaneous melanoma primary");
        _rules.add(rule);

        //M5- Abstract multiple primaries when there are separate, non-contiguous melanomas with different lateralities.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2021_CUTANEOUS_MELANOMA, "M5") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                List<String> lateralityNotRequiredSites = Arrays.asList("C440", "C448", "C449");
                if (lateralityNotRequiredSites.contains(i1.getPrimarySite()) || MphConstants.PAIRED_NO_INFORMATION.equals(i1.getLaterality()) || MphConstants.PAIRED_NO_INFORMATION.equals(
                        i2.getLaterality()) || i1.getLaterality() == null || i1.getLaterality().trim().isEmpty() || i2.getLaterality() == null || i2.getLaterality().trim().isEmpty())
                    return result;
                // mid-line (5) is considered (look the example)
                if (!Arrays.asList(MphConstants.RIGHT, MphConstants.LEFT, MphConstants.MID_LINE).containsAll(Arrays.asList(i1.getLaterality(), i2.getLaterality()))) {
                    result.setPotentialResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);
                    result.setMessageUnknownLaterality(this.getStep(), this.getGroupName());
                }
                else if (!i1.getLaterality().equals(i2.getLaterality()))
                    result.setFinalResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);

                return result;
            }
        };
        rule.setQuestion("Do the melanomas have different lateralities?");
        rule.setReason("Abstract multiple primaries when there are separate, non-contiguous melanomas with different lateralities.");
        rule.getNotes().add("A midline melanoma is a different laterality than right or left.");
        rule.getNotes().add("If the laterality of one or both melanomas is unknown, then continue through the rules.");
        rule.getNotes().add("If one or more of the sites does not require laterality to be coded (laterality required = no in Table 1), then continue through the rules.");
        rule.getExamples().add("Melanoma of the right side of the chest and melanoma at midline of the chest are different lateralities and are multiple primaries.");
        rule.getExamples().add("A melanoma of the right side of the chest and a melanoma of the left side of the chest are multiple primaries.");
        _rules.add(rule);

        //M6- Abstract multiple primaries when separate/non-contiguous tumors are two or more different subtypes/variants in
        //Column 2, Table 2 in the Site-group Instructions. Timing is irrelevant.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2021_CUTANEOUS_MELANOMA, "M6") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String subtype1 = MphConstants.CUTANEOUS_MELANOMA_2021_TABLE2_SUBTYPES.containsKey(i1.getHistology()) ? MphConstants.CUTANEOUS_MELANOMA_2021_TABLE2_SUBTYPES.get(
                        i1.getHistology()) : MphConstants.CUTANEOUS_MELANOMA_2021_TABLE2_SUBTYPES.get(i1.getIcdCode());
                String subtype2 = MphConstants.CUTANEOUS_MELANOMA_2021_TABLE2_SUBTYPES.containsKey(i2.getHistology()) ? MphConstants.CUTANEOUS_MELANOMA_2021_TABLE2_SUBTYPES.get(
                        i2.getHistology()) : MphConstants.CUTANEOUS_MELANOMA_2021_TABLE2_SUBTYPES.get(i2.getIcdCode());
                if (subtype1 != null && subtype2 != null && !subtype1.equals(subtype2))
                    result.setFinalResult(MpResult.MULTIPLE_PRIMARIES);

                return result;
            }

        };
        rule.setQuestion("Are separate/non-contiguous tumors two or more different subtypes/variants in Column 2, Table 2 in the Site-group Instructions?");
        rule.setReason("Abstract multiple primaries when separate/non-contiguous tumors are two or more different subtypes/variants in Column 2, Table 2 in the Site-group Instructions.");
        rule.getNotes().add("Timing is irrelevant.");
        rule.getExamples().add("Epithelioid cell melanoma 8771/3 and nodular melanoma 8721/3 are both subtypes/variants of melanoma NOS 8720/3.");
        _rules.add(rule);

        //M7- Abstract a single primary when synchronous, separate/non-contiguous tumors are on the same row in Table 2 in the Site-group Instructions. Tumors must have the same site code.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2021_CUTANEOUS_MELANOMA, "M7") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                boolean icd1InTable = MphConstants.CUTANEOUS_MELANOMA_2021_TABLE2_ROWS.contains(i1.getHistology()) || MphConstants.CUTANEOUS_MELANOMA_2021_TABLE2_ROWS.contains(i1.getIcdCode());
                boolean icd2InTable = MphConstants.CUTANEOUS_MELANOMA_2021_TABLE2_ROWS.contains(i2.getHistology()) || MphConstants.CUTANEOUS_MELANOMA_2021_TABLE2_ROWS.contains(i2.getIcdCode());
                if (icd1InTable && icd2InTable) {
                    List<String> lateralityNotRequiredSites = Arrays.asList("C440", "C448", "C449");
                    if (!lateralityNotRequiredSites.contains(i1.getPrimarySite()) && !Arrays.asList(MphConstants.RIGHT, MphConstants.LEFT, MphConstants.MID_LINE).containsAll(
                            Arrays.asList(i1.getLaterality(), i2.getLaterality()))) {
                        result.setFinalResult(MpResult.QUESTIONABLE);
                        result.setMessageUnknownLaterality(this.getStep(), this.getGroupName());
                        return result;
                    }
                    else if (lateralityNotRequiredSites.contains(i1.getPrimarySite()) || i1.getLaterality().equals(i2.getLaterality())) {
                        int sixtyDaysApart = GroupUtility.verifyDaysApart(i1, i2, 60);
                        if (MphConstants.DATE_VERIFY_UNKNOWN == sixtyDaysApart) {
                            result.setFinalResult(MpResult.QUESTIONABLE);
                            result.setMessageUnknownDiagnosisDate(this.getStep(), this.getGroupName());
                        }
                        else if (MphConstants.DATE_VERIFY_WITHIN == sixtyDaysApart)
                            result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);
                    }
                }
                else {
                    result.setFinalResult(MpResult.QUESTIONABLE);
                    String icd1 = i1.getIcdCode();
                    String icd2 = i2.getIcdCode();
                    String histologyNotInTable;
                    boolean bothNotInTable = false;
                    if (!icd1InTable && !icd2InTable) {
                        bothNotInTable = true;
                        histologyNotInTable = "Both " + icd1 + " and " + icd2;
                    }
                    else
                        histologyNotInTable = !icd1InTable ? icd1 : icd2;
                    result.setMessage("Unable to apply Rule " + this.getStep() + " of " + this.getGroupName() + ". " + histologyNotInTable + (bothNotInTable ? " are " : " is ") + "not in the table.");
                }
                return result;
            }

        };
        rule.setQuestion("Are synchronous, separate/non-contiguous tumors on the same row in Table 2 in the Site-group Instructions and do they have the same site code?");
        rule.setReason(
                "Abstract a single primary when synchronous, separate/non-contiguous tumors are on the same row in Table 2 in the Site-group Instructions. Tumors must have the same site code.");
        rule.getNotes().add("The same row means the tumors are:");
        rule.getNotes().add("  - The same histology (same four-digit ICD-O code) OR");
        rule.getNotes().add("  - One is the preferred term and the other is a synonym for the preferred term OR");
        rule.getNotes().add("  - An NOS and the other is a subtype/variant of that NOS");
        rule.getExamples().add(
                "Both lesions are located on the right side of the body and sites are chest C445 and back C445. Histology for the chest lesion is melanoma, NOS (8720/3) and the back lesion is nodular melanoma (8721/3). Abstract a single primary.");
        rule.getExamples().add(
                "Both lesions are located on the left leg. One lesion is spindle cell melanoma (8772/3) located on the front of the left hip C447. The other lesion is spindle cell melanoma (8772/3) located on the front of the left thigh C447. Abstract a single primary.");
        _rules.add(rule);

        //M8- Melanomas diagnosed more than 60 days apart are multiple primaries.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2021_CUTANEOUS_MELANOMA, "M8") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                int sixtyDaysApart = GroupUtility.verifyDaysApart(i1, i2, 60);
                if (MphConstants.DATE_VERIFY_UNKNOWN == sixtyDaysApart) {
                    result.setFinalResult(MpResult.QUESTIONABLE);
                    result.setMessageUnknownDiagnosisDate(this.getStep(), this.getGroupName());
                }
                else if (MphConstants.DATE_VERIFY_APART == sixtyDaysApart)
                    result.setFinalResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);
                return result;
            }
        };
        rule.setQuestion("Are there melanomas diagnosed more than 60 days apart?");
        rule.setReason("Melanomas diagnosed more than 60 days apart are multiple primaries.");
        rule.getExamples().add("An in situ melanoma that occurs more than 60 days after an invasive melanoma is a new primary.");
        rule.getExamples().add("An invasive melanoma that occurs more than 60 days after an in situ melanoma is a new primary.");
        rule.getExamples().add("An in situ melanoma that occurs more than 60 days after an in situ melanoma is a new primary.");
        _rules.add(rule);

        //M9- Melanomas that do not meet any of the above criteria are abstracted as a single primary.
        rule = new MpRuleNoCriteriaSatisfied(MphConstants.SOLID_TUMOR_2021_CUTANEOUS_MELANOMA, "M9");
        rule.setReason("Abstract a single primary when none of the previous rules apply.");
        rule.getNotes().add("Use this rule as a last resort. Please confirm that you have not overlooked an applicable rule.");
        _rules.add(rule);
    }
}
