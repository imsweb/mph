/*
 * Copyright (C) 2018 Information Management Services, Inc.
 */
package com.imsweb.mph.mpgroups;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

import com.imsweb.mph.MphConstants;
import com.imsweb.mph.MphGroup;
import com.imsweb.mph.MphInput;
import com.imsweb.mph.MphRule;
import com.imsweb.mph.MphUtils;
import com.imsweb.mph.MphUtils.MpResult;
import com.imsweb.mph.RuleExecutionContext;
import com.imsweb.mph.internal.TempRuleResult;
import com.imsweb.mph.mprules.MpRuleDifferentRowInTable;
import com.imsweb.mph.mprules.MpRuleInsituAfterInvasive;
import com.imsweb.mph.mprules.MpRuleInvasiveAfterInsituGreaterThan60Days;
import com.imsweb.mph.mprules.MpRuleInvasiveAfterInsituLessThan60Days;
import com.imsweb.mph.mprules.MpRuleNoCriteriaSatisfied;
import com.imsweb.mph.mprules.MpRulePrimarySite;
import com.imsweb.mph.mprules.MpRuleRenalPelvis;
import com.imsweb.mph.mprules.MpRuleSameRowInTable;
import com.imsweb.mph.mprules.MpRuleUreter;

public class Mp2018UrinarySitesGroup extends MphGroup {

    // Renal Pelvis, Ureter, Bladder, and Other Urinary Multiple Primary Rules
    // C659, C669, C670-C679, C680-C689
    // (Excludes lymphoma and leukemia M9590 - M9992 and Kaposi sarcoma M9140)
    public Mp2018UrinarySitesGroup() {
        super(MphConstants.STR_2018_AND_LATER_URINARY, MphConstants.SOLID_TUMOR_2018_URINARY, "C659, C669, C670-C679, C680-C689", null, null,
                "9590-9993, 9140", "2-3,6", "2018-9999");

        // Rule M4 Abstract multiple primaries when there are:
        // - Separate/non-contiguous tumors in both the right AND left renal pelvis AND
        // - No other urinary sites are involved with separate/non-contiguous tumors
        MphRule rule = new MpRuleRenalPelvis(MphConstants.SOLID_TUMOR_2018_URINARY, "M4");
        rule.setQuestion(
                "Are there separate/non-contiguous tumors in both the right renal pelvis and the left renal pelvis and no other urinary sites are involved with separate/non-contiguous tumors?");
        rule.setReason(
                "When no other urinary sites are involved with separate/non-contiguous tumors, and separate/non-contiguous tumors in in the right renal pelvis AND tumor(s) in the left renal pelvis are multiple primaries.");
        rule.getNotes().add("This rule is used only when there is no involvement by separate/non-contiguous tumors in the ureter, bladder, and urethra.");
        _rules.add(rule);

        // Rule M5 Abstract multiple primaries when there are:
        // - Separate/non-contiguous tumors in the right AND left ureter AND
        // - No other urinary sites are involved with separate/non-contiguous tumors
        rule = new MpRuleUreter(MphConstants.SOLID_TUMOR_2018_URINARY, "M5");
        rule.setQuestion("Are there separate/non-contiguous tumors in both the right ureter and the left ureter and no other urinary sites are involved with separate/non-contiguous tumors?");
        rule.setReason(
                "When no other urinary sites are involved with separate/non-contiguous tumors, and there are separate/non-contiguous tumors in both the right ureter AND tumor(s) in the left ureter are multiple primaries.");
        rule.getNotes().add("This rule is used only when there is no involvement by separate/non-contiguous tumors in the renal pelvis, bladder, and urethra.");
        _rules.add(rule);

        // Rule M6 Abstract a single primary when synchronous or simultaneous tumors are noninvasive in situ /2 urothelial carcinoma (flat tumor) 8120/2 in the following sites:
        // - Bladder C67_ AND
        // - One or both ureter(s) C669
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_URINARY, "M6") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String icd1 = i1.getIcdCode();
                String icd2 = i2.getIcdCode();
                String s1 = i1.getPrimarySite();
                String s2 = i2.getPrimarySite();
                if ("8120/2".equals(icd1) && "8120/2".equals(icd2) && ((s1.startsWith(MphConstants.BLADDER) && "C669".equals(s2)) || (s2.startsWith(MphConstants.BLADDER) && "C669".equals(s1)))) {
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
        rule.setQuestion("Are there synchronous in situ urothelial carcinomas (flat tumors) 8120/2 in the bladder (C670-C679) and one or both ureters (C669)?");
        rule.setReason(
                "Abstract a single primary when synchronous tumors in the bladder (C670-C679) and one or both ureters (C669) are noninvasive in situ urothelial carcinoma (flat tumor) 8120/2.");
        rule.getNotes().add("No other urinary organs are involved.");
        rule.getNotes().add(
                "Use this rule ONLY for noninvasive in situ urothelial carcinoma (may be called noninvasive urothelial carcinoma or noninvasive flat tumor). For other histologies, continue through the rules.");
        rule.getNotes().add(
                "Urothelial carcinoma in situ spreads by intramucosal extension and may involve large areas of mucosal surface. The default for these cases is coding a bladder primary.");
        _rules.add(rule);

        // Rule M7 Abstract multiple primaries when an invasive tumor occurs more than 60 days after an in situ tumor.
        rule = new MpRuleInvasiveAfterInsituGreaterThan60Days(MphConstants.SOLID_TUMOR_2018_URINARY, "M7");
        rule.setQuestion("Was an invasive tumor diagnosed more than 60 days after an in situ tumor?");
        rule.setReason("Abstract multiple primaries when an invasive tumor occurs more than 60 days after an in situ tumor.");
        rule.getNotes().add("The rules are hierarchical. Only use this rule when none of the previous rules apply.");
        rule.getNotes().add("Abstract both the invasive and in situ tumors.");
        _rules.add(rule);

        // Rule M8 Abstract a single primary when the patient has multiple occurrences of /2 urothelial carcinoma in the bladder. Tumors may be any combination of:
        //        - In situ urothelial carcinoma 8120/2 AND/OR
        //        - Papillary urothelial carcinoma noninvasive 8130/2 (does not include micropapillary subtype)
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_URINARY, "M8") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                if (MphConstants.INSITU.equals(i1.getBehavior()) && MphConstants.INSITU.equals(i2.getBehavior()) && i1.getPrimarySite().startsWith(MphConstants.BLADDER) && i2.getPrimarySite()
                        .startsWith(MphConstants.BLADDER) && MphConstants.URINARY_2018_UROTHELIAL_CARCINOMAS_EXCLUDE_MICROPAPILLARY.containsAll(Arrays.asList(i1.getHistology(), i2.getHistology())))
                    result.setFinalResult(MpResult.SINGLE_PRIMARY);
                return result;
            }
        };
        rule.setQuestion("Are there multiple occurrences of /2 urothelial carcinoma in the bladder?");
        rule.setReason("Abstract a single primary when the patient has multiple occurrences of /2 urothelial carcinoma in the bladder.");
        rule.getNotes().add("Tumors may be any combination of:");
        rule.getNotes().add("  - In situ urothelial carcinoma 8120/2 AND/OR");
        rule.getNotes().add("  - Papillary urothelial carcinoma noninvasive 8130/2 (does not include micropapillary subtype)");
        rule.getNotes().add("Timing is irrelevant. Tumors may be synchronous or non-synchronous.");
        rule.getNotes().add("Abstract only one /2 urothelial bladder primary per the patient's lifetime.");
        rule.getNotes().add("There are no /2 subtypes for urothelial carcinoma with the exception of papillary urothelial carcinoma.");
        rule.getExamples().add(
                "On 1/3/2018, the patient had a TURBT with a diagnosis of in situ urothelial carcinoma 8120/2. On 5/8/2019, pathology from TURBT is papillary urothelial carcinoma non-invasive 8130/2. This is a single primary; the papillary urothelial carcinoma is recorded as a recurrence for those registrars who collect recurrence data.");
        _rules.add(rule);

        //Rule M9 Abstract multiple primaries when the patient has micropapillary urothelial carcinoma 8131/3 AND a urothelial carcinoma 8120 (including papillary 8130). Tumors may be in the same urinary site OR in any combination of urinary sites (C67._, C65.9, C66.9, C68._).
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_URINARY, "M9") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                if (GroupUtility.differentCategory(i1.getHistology(), i2.getHistology(), Collections.singletonList("8131"), MphConstants.URINARY_2018_UROTHELIAL_CARCINOMAS_EXCLUDE_MICROPAPILLARY))
                    result.setFinalResult(MpResult.MULTIPLE_PRIMARIES);
                return result;
            }
        };
        rule.setQuestion("Does the patient have micropapillary urothelial carcinoma 8131/3 and urothelial carcinoma 8120 (including papillary 8130) in the same or different urinary sites?");
        rule.setReason(
                "Abstract multiple primaries when the patient has micropapillary urothelial carcinoma 8131/3 AND a urothelial carcinoma 8120 (including papillary 8130). Tumors may be in the same urinary site OR in any combination of urinary sites (C67._, C65.9, C66.9, C68._).");
        rule.getNotes().add(
                "Micropapillary urothelial carcinoma is an extremely aggressive neoplasm. It is important to abstract a new primary to capture the incidence of micropapillary urothelial carcinoma. Micropapillary is excluded from the typical \"NOS and subtype/variant\" rule (same row in Table 2).");
        _rules.add(rule);

        // Rule M10 Abstract a single primary when the patient has multiple invasive urothelial cell carcinomas in the bladder. All tumors are either:
        // - Multiple occurrences of urothelial or urothelial subtypes (with exception of micropapillary) OR
        // - Multiple occurrences of micropapillary
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_URINARY, "M10") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String h1 = i1.getHistology();
                String h2 = i2.getHistology();
                if (MphConstants.MALIGNANT.equals(i1.getBehavior()) && MphConstants.MALIGNANT.equals(i2.getBehavior()) && i1.getPrimarySite().startsWith(MphConstants.BLADDER) && i2.getPrimarySite()
                        .startsWith(MphConstants.BLADDER) && MphConstants.URINARY_2018_UROTHELIAL_CARCINOMAS.containsAll(Arrays.asList(h1, h2)))
                    result.setFinalResult(MpResult.SINGLE_PRIMARY);
                return result;
            }
        };
        rule.setQuestion("Are there multiple invasive urothelial cell carcinomas in the bladder?");
        rule.setReason("Multiple invasive urothelial cell carcinomas in the bladder are a single primary.");
        rule.getNotes().add("  - All tumors are multiple occurrences of urothelial or urothelial subtypes (with exception of micropapillary) OR");
        rule.getNotes().add("  - All tumors are multiple occurrences of micropapillary");
        rule.getNotes().add("Timing is irrelevant. Tumors may be synchronous or non-synchronous.");
        rule.getNotes().add("Abstract only one /3 invasive urothelial bladder primary AND only one micropapillary urothelial 8131/3 bladder primary per the patient's lifetime.");
        rule.getNotes().add("  - An occurrence of micropapillary and an occurrence of urothelial carcinoma would be multiple primaries (see previous rules).");
        _rules.add(rule);

        // Rule M11 Abstract multiple primaries when the patient has a subsequent tumor diagnosed more than three years after the original diagnosis or the most recent recurrence.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_URINARY, "M11") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                //This rule does not apply when both/all tumors are urothelial carcinoma of the bladder.
                if (i1.getPrimarySite().startsWith(MphConstants.BLADDER) && i2.getPrimarySite().startsWith(MphConstants.BLADDER) && new HashSet<>(
                        MphConstants.URINARY_2018_UROTHELIAL_CARCINOMAS_EXCLUDE_MICROPAPILLARY).containsAll(Arrays.asList(i1.getHistology(), i2.getHistology())))
                    return result;
                int diff = GroupUtility.verifyYearsApart(i1, i2, 3);
                if (MphConstants.DATE_VERIFY_UNKNOWN == diff) {
                    result.setPotentialResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);
                    result.setMessageUnknownDiagnosisDate(this.getStep(), this.getGroupName());
                }
                else if (MphConstants.DATE_VERIFY_APART == diff)
                    result.setFinalResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);

                return result;
            }
        };
        rule.setQuestion("Was a subsequent tumor diagnosed more than three years after the original diagnosis or the most recent recurrence?");
        rule.setReason("Abstract multiple primaries when the patient has a subsequent tumor diagnosed more than three years after the original diagnosis or the most recent recurrence.");
        rule.getNotes().add("This rule does not apply when both/all tumors are urothelial carcinoma of the bladder (all subtypes/variants of 8120 except for 8131).");
        rule.getNotes().add("This rule only applies if the patient did not have persistent, progressive, or stable disease preceding the subsequent tumor.");
        rule.getNotes().add("When there is no information available about disease progression, persistence, or recurrence, assume there is none and apply this rule.");
        rule.getNotes().add(
                "Start the time interval from the date of the most recent recurrence. If there was no recurrence, or it is unknown/not documented whether there was one, use the date of diagnosis.");
        rule.getExamples().add(
                "Patient is diagnosed with multifocal/multicentric urothelial carcinoma in the ureter and renal pelvis in January 2021. Both the kidney and ureter are surgically removed. In June 2025, the patient presents with tumor in the contralateral ureter. The managing PAPP states this is a recurrence of the original urothelial carcinoma. Abstract a new primary for the 2025 ureter carcinoma. This is an exception to Rule M3, so the case continues through the rules.");
        rule.getExamples().add(
                "Patient is diagnosed with invasive papillary urothelial carcinoma of the right ureter in 2022 and had no documented disease until 2026, when a bladder biopsy showed non-invasive papillary carcinoma. Abstract a new primary.");
        _rules.add(rule);

        // Rule M12 Abstract a single primary when there are urothelial carcinomas in multiple urinary organs.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_URINARY, "M12") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String h1 = i1.getHistology();
                String h2 = i2.getHistology();
                if (areTwoDifferentUrinarySites(i1.getPrimarySite(), i2.getPrimarySite()) && MphConstants.URINARY_2018_UROTHELIAL_CARCINOMAS.contains(h1)
                        && MphConstants.URINARY_2018_UROTHELIAL_CARCINOMAS.contains(h2))
                    result.setFinalResult(MpResult.SINGLE_PRIMARY);
                return result;
            }
        };
        rule.setQuestion("Are there urothelial carcinomas in multiple urinary organs?");
        rule.setReason("Urothelial carcinomas in multiple urinary organs are a single primary.");
        rule.getNotes().add("  - All tumors are urothelial or urothelial subtypes (with exception of micropapillary) OR");
        rule.getNotes().add("  - All tumors are micropapillary");
        rule.getNotes().add("This rule does not apply to any other carcinomas, melanomas, or sarcomas.");
        rule.getNotes().add("This rule applies to multiple tumors that occur less than 3 years apart.");
        rule.getNotes().add("Behavior is irrelevant.");
        rule.getNotes().add("This rule applies to multifocal/multicentric carcinoma which involves two or more of the following urinary sites:");
        rule.getNotes().add("  - Renal pelvis");
        rule.getNotes().add("  - Bladder");
        rule.getNotes().add("  - Ureter");
        rule.getNotes().add("  - Urethra");
        _rules.add(rule);

        // Rule M13 Abstract multiple primaries when separate/non-contiguous tumors are two or more different subtypes/variants in Column 2 of Table 2 in the Site-group Instructions. Timing is irrelevant.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2018_URINARY, "M13") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String h1 = i1.getHistology();
                String icd1 = i1.getIcdCode();
                String h2 = i2.getHistology();
                String icd2 = i2.getIcdCode();
                String subtype1 = MphConstants.URINARY_2018_TABLE2_SUBTYPES.containsKey(h1) ? MphConstants.URINARY_2018_TABLE2_SUBTYPES.get(h1) : MphConstants.URINARY_2018_TABLE2_SUBTYPES.get(icd1);
                String subtype2 = MphConstants.URINARY_2018_TABLE2_SUBTYPES.containsKey(h2) ? MphConstants.URINARY_2018_TABLE2_SUBTYPES.get(h2) : MphConstants.URINARY_2018_TABLE2_SUBTYPES.get(icd2);
                if (subtype1 != null && subtype2 != null && !subtype1.equals(subtype2))
                    result.setFinalResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);
                return result;
            }
        };
        rule.setQuestion("Are separate/non-contiguous tumors two or more different subtypes/variants in Column 2, Table 2 in the Site-group Instructions?");
        rule.setReason("Separate/non-contiguous tumors that are two or more different subtypes/variants in Column 2, Table 2 in the Site-group Instructions, are multiple primaries.");
        rule.getNotes().add("Timing is irrelevant.");
        rule.getNotes().add("The tumors may be subtypes/variants of the same or different NOS histologies.");
        rule.getNotes().add(
                "  - Same NOS: Leiomyosarcoma 8890/3 and liposarcoma 8850/3 are both subtypes of sarcoma NOS 8800/3 but are distinctly different histologies. Abstract multiple primaries.");
        rule.getNotes().add(
                "  - Different NOS: Verrucous carcinoma 8051 is a subtype of squamous cell carcinoma NOS 8070; giant cell urothelial carcinoma 8031 is a subtype of urothelial carcinoma 8120. They are distinctly different histologies. Abstract multiple primaries.");
        rule.getNotes().add("This rule does not apply to urothelial subtypes in the bladder (see previous rules).");
        _rules.add(rule);

        // Rule M14 Abstract multiple primaries when separate/non-contiguous tumors are on different rows in Table 2 in the Site-group Instructions. Timing is irrelevant.
        rule = new MpRuleDifferentRowInTable(MphConstants.SOLID_TUMOR_2018_URINARY, "M14", MphConstants.URINARY_2018_TABLE2_ROWS);
        rule.setQuestion("Are separate/non-contiguous tumors on different rows in Table 2 in the Site-group Instructions?");
        rule.setReason("Separate/non-contiguous tumors that are on different rows in Table 2 in the Site-group Instructions, are multiple primaries.");
        rule.getNotes().add("Timing is irrelevant.");
        rule.getNotes().add("Each row in the table is a distinctly different histology.");
        rule.getNotes().add("  - Histologies can be in any column; however, the histologies must be on different rows.");
        rule.getExamples().add(
                "Small cell neuroendocrine carcinoma 8041 and urothelial carcinoma 8120 are on different rows of Table 2. Abstract two primaries, one for the small cell neuroendocrine carcinoma and a second for the urothelial carcinoma.");
        _rules.add(rule);

        // M15- Tumors in sites with ICD-O-3 topography codes that are different at the second (C?xx) and/or third (Cx?x) character are multiple primaries.
        rule = new MpRulePrimarySite(MphConstants.SOLID_TUMOR_2018_URINARY, "M15");
        rule.setQuestion("Do the ICD-O site codes differ at the second (CXxx) and/or third (CxXx) character?");
        rule.setReason("Abstract multiple primaries when the ICD-O site code differs at the second (CXxx) and/or third (CxXx) character.");
        rule.getNotes().add("Tumors with site codes that differ at the second and/or third character are in different primary sites.");
        rule.getExamples().add("A breast tumor C50x and a bladder tumor C67x differ at the second and third characters (CXXx).");
        rule.getExamples().add("A prostate tumor C61.9 and a bladder tumor C67x differ at the third character (CxXx).");
        _rules.add(rule);

        // Rule M16 Abstract a single primary when synchronous, separate/non-contiguous tumors are on the same row in Table 2 in the Site-group Instructions.
        rule = new MpRuleSameRowInTable(MphConstants.SOLID_TUMOR_2018_URINARY, "M16", MphConstants.URINARY_2018_TABLE2_ROWS, true);
        rule.setQuestion("Are synchronous, separate/non-contiguous tumors on the same row in Table 2 in the Site-group Instructions?");
        rule.setReason("Synchronous, separate/non-contiguous tumors that are on the same row in Table 2 in the Site-group Instructions are a single primary.");
        rule.getNotes().add("The same row means the tumors are:");
        rule.getNotes().add("  - The same histology (same four-digit ICD-O code) OR");
        rule.getNotes().add("  - One is the preferred term and the other is a synonym for the preferred term (indented under the preferred term) OR");
        rule.getNotes().add("  - An NOS and the other is a subtype/variant of that NOS OR");
        rule.getNotes().add("  - A subtype/variant with an indented subtype/variant");
        rule.getExamples().add(
                "TURBT shows invasive papillary urothelial carcinoma 8130/3 and CIS/in situ urothelial carcinoma 8120/2. Abstract a single primary. Papillary urothelial carcinoma and urothelial carcinoma are on the same row in Table 2.");
        _rules.add(rule);

        // Rule M17 Abstract a single primary (the invasive) when an in situ tumor is diagnosed after an invasive tumor AND tumors occur in the same urinary site.
        rule = new MpRuleInsituAfterInvasive(MphConstants.SOLID_TUMOR_2018_URINARY, "M17");
        rule.setQuestion("Was an in situ tumor diagnosed after an invasive tumor in the same urinary site?");
        rule.setReason("Abstract a single primary (the invasive) when an in situ tumor is diagnosed after an invasive tumor AND tumors occur in the same urinary site.");
        rule.getNotes().add("The rules are hierarchical. Only use this rule when none of the previous rules apply.");
        rule.getNotes().add("The tumors may be an NOS and a subtype/variant of that NOS. See Table 2 in the Site-group Instructions for listings of NOS and subtype/variants.");
        _rules.add(rule);

        // Rule M18 Abstract a single primary (the invasive) when an invasive tumor is diagnosed less than or equal to 60 days after an in situ tumor AND tumors occur in the same urinary site.
        rule = new MpRuleInvasiveAfterInsituLessThan60Days(MphConstants.SOLID_TUMOR_2018_URINARY, "M18");
        rule.setQuestion("Was an invasive tumor diagnosed less than or equal to 60 days after an in situ tumor in the same urinary site?");
        rule.setReason(
                "Abstract a single primary (the invasive) when an invasive tumor is diagnosed less than or equal to 60 days after an in situ tumor AND tumors occur in the same urinary site.");
        rule.getNotes().add("The rules are hierarchical. Only use this rule when none of the previous rules apply.");
        rule.getNotes().add("The tumors may be an NOS and a subtype/variant of that NOS. See Table 2 in the Site-group Instructions for listings of NOS and subtype/variants.");
        rule.getNotes().add("When the case has been abstracted, change behavior code on original abstract from /2 to /3. Do not change date of diagnosis.");
        rule.getNotes().add("If the case has already been submitted to the central registry, report all changes.");
        _rules.add(rule);

        // Rule M19 Abstract a single primary when tumors do not meet any of the above criteria.
        rule = new MpRuleNoCriteriaSatisfied(MphConstants.SOLID_TUMOR_2018_URINARY, "M19");
        rule.setReason("Abstract a single primary when none of the previous rules apply.");
        rule.getNotes().add("Use this rule as a last resort. Please confirm that you have not overlooked an applicable rule.");
        _rules.add(rule);
    }

    private boolean areTwoDifferentUrinarySites(String s1, String s2) {
        return MphConstants.URINARY_2018_URINARY_SITES.contains(s1) && MphConstants.URINARY_2018_URINARY_SITES.contains(s2) && !s1.substring(0, 3).equals(s2.substring(0, 3));
    }
}

