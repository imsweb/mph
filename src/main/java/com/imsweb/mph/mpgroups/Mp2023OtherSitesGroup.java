/*
 * Copyright (C) 2013 Information Management Services, Inc.
 */
package com.imsweb.mph.mpgroups;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.imsweb.mph.MphConstants;
import com.imsweb.mph.MphGroup;
import com.imsweb.mph.MphInput;
import com.imsweb.mph.MphRule;
import com.imsweb.mph.MphUtils;
import com.imsweb.mph.MphUtils.MpResult;
import com.imsweb.mph.RuleExecutionContext;
import com.imsweb.mph.internal.TempRuleResult;
import com.imsweb.mph.mprules.MpRuleInvasiveAfterInsituGreaterThan60Days;
import com.imsweb.mph.mprules.MpRuleKaposiSarcoma;
import com.imsweb.mph.mprules.MpRuleNoCriteriaSatisfied;
import com.imsweb.mph.mprules.MpRulePrimarySite;
import com.imsweb.mph.mprules.MpRuleRetinoblastoma;
import com.imsweb.mph.mprules.MpRuleThyroidFollicularPapillary;
import com.imsweb.mph.mprules.MpRuleYearsApart;

//S3776 - Cognitive Complexity of methods should not be too high => some of the rules are complicated by definition
@SuppressWarnings("java:S3776")
public class Mp2023OtherSitesGroup extends MphGroup {

    //Excludes Head and Neck, Colon, Lung, Melanoma of Skin, Breast, Kidney, Renal Pelvis, Ureter, Bladder, Brain, Lymphoma and Leukemia
    public Mp2023OtherSitesGroup() {
        super(MphConstants.STR_2023_AND_LATER_OTHER_SITES, MphConstants.SOLID_TUMOR_2023_OTHER_SITES, null, null, null, "9590-9993", "2-3,6", "2023-9999");

        //M4- Acinar Adenocarcinoma (8140) of the prostate is always a single primary. (C619, 8140)
        MphRule rule = new MphRule(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M4") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String h1 = i1.getHistology();
                String icd1 = i1.getIcdCode();
                String h2 = i2.getHistology();
                String icd2 = i2.getIcdCode();
                if (MphConstants.PROSTATE.equals(i1.getPrimarySite()) && MphConstants.PROSTATE.equals(i2.getPrimarySite()) &&
                        (MphConstants.ADENOCARCINOMA_PROSTATE_SUBTYPES.contains(h1) || MphConstants.ADENOCARCINOMA_PROSTATE_SUBTYPES.contains(icd1)) &&
                        (MphConstants.ADENOCARCINOMA_PROSTATE_SUBTYPES.contains(h2) || MphConstants.ADENOCARCINOMA_PROSTATE_SUBTYPES.contains(icd2)))
                    result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);
                return result;
            }
        };
        rule.setQuestion("Is the diagnosis acinar adenocarcinoma of the prostate (8140/3) or a subtype variant listed in Table 3?");
        rule.setReason("Acinar adenocarcinoma (8140) of the prostate is always a single primary.");
        rule.getNotes().add("Report only one adenocarcinoma of the prostate per patient lifetime.");
        rule.getNotes().add("95% of prostate malignancies are the common (acinar) adenocarcinoma histology (8140/3).");
        rule.getNotes().add("The rule applies to multiple occurrences of acinar adenocarcinoma of prostate and/or subtype variants of acinar adenocarcinoma of prostate listed in Table 3.");
        _rules.add(rule);

        //M5 - Abstract a single primary when a patient with a previous diagnosis of acinar adenocarcinoma (or a subtype variant of
        //8140/3) of the prostate that was treated with radiation and/or androgen deprivation therapy (ADT, a form of hormonal
        //therapy) has a subsequent diagnosis within the prostate of:
        //- Adenocarcinoma with neuroendocrine differentiation (8574/3)
        //- Adenosquamous carcinoma (8560/3)
        //- Small cell carcinoma (8041/3)
        //- Squamous cell carcinoma (8070/3)
        //Note 1: Per consultation with a male genital and urinary subject matter expert pathologist, these tumors should be considered
        //treatment-related and not a new primary.
        //Note 2: Do not update the histology.
        //Example: Patient diagnosed with prostate adenocarcinoma in 2020 and was treated with radiation and hormone therapy. No
        //documented disease on follow-up. In 2026, patient underwent prostatectomy which showed small cell carcinoma. This
        //is a single primary (recurrence); do not update the histology.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M5") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                List<String> acinarCodes =  Arrays.asList("8140/3", "8572/3", "8500/2", "8500/3", "8201/3", "8260/3", "8230/3", "8480/3", "8490/3");
                List<String> otherCodes = Arrays.asList("8574/3", "8560/3", "8041/3", "8070/3");

                String icd1 = i1.getIcdCode();
                String icd2 = i2.getIcdCode();

                if (MphConstants.PROSTATE.equals(i1.getPrimarySite())
                        && MphConstants.PROSTATE.equals(i2.getPrimarySite())
                        && GroupUtility.differentCategory(icd1, icd2, acinarCodes, otherCodes)) {
                    int laterDx = GroupUtility.compareDxDate(i1, i2);
                    boolean acinarDiagnosedFirst =
                            (acinarCodes.contains(icd1) && laterDx == MphConstants.COMPARE_DX_SECOND_LATEST)
                                    || (acinarCodes.contains(icd2) && laterDx == MphConstants.COMPARE_DX_FIRST_LATEST);

                    if (acinarDiagnosedFirst || laterDx == MphConstants.COMPARE_DX_UNKNOWN) {
                        result.setMessage("Treatment information is unavailable to evaluate rule " + this.getStep() + ".");
                        result.setFinalResult(MpResult.QUESTIONABLE);
                    }
                }

                return result;
            }
        };
        rule.setQuestion("Was a previous diagnosis of acinar adenocarcinoma (or a subtype variant of 8140/3) of the prostate treated with radiation and/or androgen deprivation therapy (ADT) before a subsequent diagnosis in the prostate of any of the following?\n" +
                "  - Adenocarcinoma with neuroendocrine differentiation (8574/3)\n" +
                "  - Adenosquamous carcinoma (8560/3)\n" +
                "  - Small cell carcinoma (8041/3)\n" +
                "  - Squamous cell carcinoma (8070/3)");
        rule.setReason("Abstract a single primary when a patient with a previous diagnosis of acinar adenocarcinoma (or a subtype variant of 8140/3) of the prostate that was treated with radiation and/or androgen deprivation therapy (ADT, a form of hormonal therapy) has a subsequent diagnosis within the prostate of:\n" +
                "  - Adenocarcinoma with neuroendocrine differentiation (8574/3)\n" +
                "  - Adenosquamous carcinoma (8560/3)\n" +
                "  - Small cell carcinoma (8041/3)\n" +
                "  - Squamous cell carcinoma (8070/3)");
        rule.getNotes().add("Per consultation with a male genital and urinary subject matter expert pathologist, these tumors should be considered treatment-related and not a new primary.");
        rule.getNotes().add("Do not update the histology.");
        rule.getExamples().add(
                "Patient diagnosed with prostate adenocarcinoma in 2020 and was treated with radiation and hormone therapy. No documented disease on follow-up. In 2026, patient underwent prostatectomy which showed small cell carcinoma. This is a single primary (recurrence); do not update the histology.");
        _rules.add(rule);

        //M6- Retinoblastoma is always a single primary (unilateral or bilateral). (9510, 9511, 9512, 9513)
        rule = new MpRuleRetinoblastoma(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M6");
        rule.setQuestion("Is the diagnosis unilateral or bilateral retinoblastoma?");
        rule.setReason("Retinoblastoma is always a single primary (unilateral or bilateral).");
        _rules.add(rule);

        //M7- Kaposi sarcoma (any site or sites) is always a single primary.
        rule = new MpRuleKaposiSarcoma(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M7");
        rule.setQuestion("Is the diagnosis Kaposi sarcoma of any site or sites?");
        rule.setReason("Kaposi sarcoma (of any site(s)) is always a single primary.");
        _rules.add(rule);

        //M8- Abstract multiple primaries when separate/non-contiguous tumors are anaplastic carcinoma and any other histologies in the thyroid.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M8") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String site1 = i1.getPrimarySite();
                String site2 = i2.getPrimarySite();
                String icd1 = i1.getIcdCode();
                String icd2 = i2.getIcdCode();
                if (MphConstants.THYROID.equals(site1) && MphConstants.THYROID.equals(site2) && GroupUtility.differentCategory(icd1, icd2, MphConstants.ANAPLASTIC_CARCINOMA,
                        MphConstants.OTHER_THYROID_HISTOLOGIES))
                    result.setFinalResult(MpResult.MULTIPLE_PRIMARIES);
                return result;
            }
        };
        rule.setQuestion("Are separate/non-contiguous tumors anaplastic carcinoma and any other histologies in the thyroid?");
        rule.setReason("Abstract multiple primaries when separate/non-contiguous tumors are anaplastic carcinoma and any other histologies in the thyroid.");
        rule.getNotes().add("This rule does not apply to multiple tumors that are anaplastic carcinoma and undifferentiated carcinoma.");
        _rules.add(rule);

        //M9- Bilateral epithelial tumors (8000-8799) of the ovary within 60 days are a single primary. Ovary = C569
        rule = new MphRule(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M9") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String site1 = i1.getPrimarySite().toUpperCase();
                String site2 = i2.getPrimarySite().toUpperCase();
                String hist1 = i1.getHistology();
                String hist2 = i2.getHistology();
                if (MphConstants.OVARY.equals(site1) && MphConstants.OVARY.equals(site2) && Integer.parseInt(hist1) <= 8799 && Integer.parseInt(hist2) <= 8799) {
                    boolean sameRow = false;
                    boolean subTypes = false;
                    if (!hist1.equals(hist2)) {
                        //check if they are subtypes
                        Map<String, String> map1 = MphConstants.OTHER_SITES_2023_TABLE_SUBTYPES_FOR_SITE.get(i1.getPrimarySite());
                        Map<String, String> map2 = MphConstants.OTHER_SITES_2023_TABLE_SUBTYPES_FOR_SITE.get(i2.getPrimarySite());
                        if (map1 != null && map2 != null) {
                            String h1 = i1.getHistology();
                            String icd1 = i1.getIcdCode();
                            String h2 = i2.getHistology();
                            String icd2 = i2.getIcdCode();
                            String subtype1 = map1.containsKey(h1) ? map1.get(h1) : map1.get(icd1);
                            String subtype2 = map2.containsKey(h2) ? map2.get(h2) : map2.get(icd2);
                            if (subtype1 != null && subtype2 != null && !subtype1.contains(subtype2) && !subtype2.contains(subtype1))
                                subTypes = true;
                        }
                        //If they are not subtypes, let's check if they are same row
                        if (!subTypes) {
                            map1 = MphConstants.OTHER_SITES_2023_TABLE_ROWS_FOR_SITE.get(i1.getPrimarySite());
                            map2 = MphConstants.OTHER_SITES_2023_TABLE_ROWS_FOR_SITE.get(i2.getPrimarySite());
                            String row1 = map1.containsKey(hist1) ? map1.get(hist1) : map1.get(i1.getIcdCode());
                            String row2 = map2.containsKey(hist2) ? map2.get(hist2) : map2.get(i2.getIcdCode());
                            sameRow = row1 != null && row1.equals(row2);
                        }
                    }

                    if (hist1.equals(hist2) || sameRow) {
                        int sixtyDaysApart = GroupUtility.verifyDaysApart(i1, i2, 60);
                        if (MphConstants.DATE_VERIFY_UNKNOWN == sixtyDaysApart) {
                            result.setPotentialResult(MphUtils.MpResult.SINGLE_PRIMARY);
                            result.setMessageUnknownDiagnosisDate(this.getStep(), this.getGroupName());
                        }
                        else if (MphConstants.DATE_VERIFY_WITHIN == sixtyDaysApart)
                            result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);
                    }
                }
                return result;
            }
        };
        rule.setQuestion("Are there bilateral epithelial tumors (8000-8799) of the ovary within 60 days of diagnosis?");
        rule.setReason("Bilateral epithelial tumors (8000-8799) of the ovary within 60 days are a single primary.");
        rule.getNotes().add("Tumors must be same histology or be an NOS and subtype/variant (are on the same row in Table 13).");
        rule.getNotes().add("Same row means the tumors are:");
        rule.getNotes().add("  - The same histology (same four-digit ICD-O code) OR");
        rule.getNotes().add("  - One is the preferred term and the other is a synonym for the preferred term (indented under the preferred term) OR");
        rule.getNotes().add("  - An NOS and the other is a subtype/variant of that NOS");
        _rules.add(rule);

        // M10 - Tumors on both sides (right and left) of a site listed in Table 1 are multiple primaries.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M10") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                List<String> pairedSites = Arrays.asList("C384", "C400", "C401", "C402", "C403", "C441", "C442", "C443", "C444", "C445", "C446", "C447", "C471", "C472", "C491", "C492",
                        "C569",
                        "C570", "C620-C629", "C630", "C631", "C690-C699", "C740-C749", "C754");

                if (GroupUtility.isPairedSites(i1.getPrimarySite(), i2.getPrimarySite(), pairedSites)) {
                    if (!GroupUtility.validPairedSiteLaterality(i1.getLaterality(), i2.getLaterality())) {
                        result.setPotentialResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);
                        result.setMessageUnknownLaterality(this.getStep(), this.getGroupName());
                    }
                    else if (GroupUtility.areOppositeSides(i1.getLaterality(), i2.getLaterality()))
                        result.setFinalResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);
                }

                return result;
            }
        };
        rule.setQuestion("Are there tumors in both the left and right sides of a paired site (Table 1)?");
        rule.setReason("Tumors on both sides (right and left) of a site listed in Table 1 are multiple primaries.");
        _rules.add(rule);

        //M11 - Adenocarcinoma in adenomatous polyposis coli (familial polyposis) with one or more in situ or malignant polyps is a single primary.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M11") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                String site1 = i1.getPrimarySite();
                String site2 = i2.getPrimarySite();
                boolean isSiteInRange = site1.startsWith(MphConstants.SMALL_BOWEL) && site2.startsWith(MphConstants.SMALL_BOWEL);
                boolean isOneMalignant = MphConstants.MALIGNANT.equals(i1.getBehavior()) || MphConstants.MALIGNANT.equals(i2.getBehavior());
                if (isSiteInRange && isOneMalignant && GroupUtility.differentCategory(i1.getHistology(), i2.getHistology(), MphConstants.FAMILIAL_ADENOMATOUS_POLYPOSIS, MphConstants.POLYP))
                    result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);

                return result;
            }
        };
        rule.setQuestion("Is the diagnosis adenocarcinoma in adenomatous polyposis coli (familial polyposis) with one or more in situ or malignant polyps?");
        rule.setReason("Adenocarcinoma in adenomatous polyposis coli (familial polyposis) with one or more in situ or malignant polyps is a single primary.");
        rule.getNotes().add("Tumors may be present in a single or multiple segments of small bowel, colon, rectosigmoid, rectum.");
        _rules.add(rule);

        //M12 - Abstract multiple primaries when the patient has a subsequent tumor diagnosed more than one year after the original diagnosis or the most recent recurrence.
        rule = new MpRuleYearsApart(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M12", 1);
        rule.setQuestion("Was a subsequent tumor diagnosed more than one year after the original diagnosis or the most recent recurrence?");
        rule.setReason("Abstract multiple primaries when the patient has a subsequent tumor diagnosed more than one year after the original diagnosis or the most recent recurrence.");
        rule.getNotes().add("This rule only applies if the patient did not have persistent, progressive, or stable disease preceding the subsequent tumor.");
        rule.getNotes().add("When there is no information available about disease progression, persistence, or recurrence, assume there is none and apply this rule.");
        rule.getNotes().add(
                "Start the time interval from the date of the most recent recurrence. If there was no recurrence, or it is unknown/not documented whether there was one, use the date of diagnosis.");
        rule.getNotes().add("Exception: A subsequent/new tumor in the thyroid bed following a total thyroidectomy is recurrence and not a new primary regardless of timing.");
        _rules.add(rule);

        //M13 - Tumors in sites with ICD-O-3 topography codes that are different at the second (C?xx) and/or third (Cx?x) character are multiple primaries.
        rule = new MpRulePrimarySite(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M13");
        rule.setQuestion("Do the ICD-O-3 topography codes differ at the second (CXxx) and/or third (CxXx) character?");
        rule.setReason("Tumors with ICD-O-3 topography codes that are different at the second (CXxx) and/or third characters (CxXx) are multiple primaries.");
        rule.getExamples().add("A tumor in the penis C609 and a tumor in the rectum C209 have different second characters in their ICD-O-3 topography codes, so they are multiple primaries.");
        rule.getExamples().add("A tumor in the cervix C539 and a tumor in the vulva C519 have different third characters in their ICD-O-3 topography codes, so they are multiple primaries.");
        _rules.add(rule);

        //M14 - Tumors with ICD-O-3 topography codes that differ only at the fourth character (Cxx?) and are in any one of the following primary sites are multiple primaries. ** Anus and anal canal (C21_) Bones, joints, and articular cartilage (C40_- C41_) Connective subcutaneous and other soft tissues (C49_) Skin (C44_)
        rule = new MphRule(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M14") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                List<String> list = Arrays.asList("C21", "C40", "C41", "C49", "C44");
                //primary sites should be the same at their 2nd and 3rd digit to pass M11, so if site 1 is in the list site 2 also is.
                if ((list.contains(i1.getPrimarySite().substring(0, 3)) && i1.getPrimarySite().charAt(3) != i2.getPrimarySite().charAt(3)))
                    result.setFinalResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);
                return result;
            }
        };
        rule.setQuestion("Do the ICD-O-3 topography codes differ only at the fourth character (CxxX) within any one of the following primary sites?\n" +
                "  - Anus and anal canal (C21_)\n" +
                "  - Bone, joints, and articular cartilage (C40_ to C41_)\n" +
                "  - Connective, subcutaneous and other soft tissues (C49_)\n" +
                "  - Skin (C44_)");
        rule.setReason("Tumors with ICD-O-3 topography codes that differ only at the fourth character (CxxX) and are in any one of the following primary sites are multiple primaries.\n" +
                "  - Anus and anal canal (C21_)\n" +
                "  - Bone, joints, and articular cartilage (C40_ to C41_)\n" +
                "  - Connective, subcutaneous and other soft tissues (C49_)\n" +
                "  - Skin (C44_)");
        _rules.add(rule);

        //M15 - A de novo (frank) in situ or malignant adenocarcinoma and an in situ or malignant tumor in a polyp are a single primary.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M15") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                List<String> insituOrMalignant = Arrays.asList(MphConstants.INSITU, MphConstants.MALIGNANT);
                List<String> adenocarcinoma = new ArrayList<>(MphConstants.ADENOCARCINOMA_SPECIFIC);
                adenocarcinoma.addAll(MphConstants.ADENOCARCINOMA_NOS);
                if (insituOrMalignant.containsAll(Arrays.asList(i1.getBehavior(), i2.getBehavior())) && !MphConstants.POLYP.containsAll(Arrays.asList(i1.getHistology(), i2.getHistology()))
                        && GroupUtility.differentCategory(i1.getHistology(), i2.getHistology(), adenocarcinoma, MphConstants.POLYP))
                    result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);
                return result;
            }
        };
        rule.setQuestion("Is there a frank in situ or malignant adenocarcinoma and an in situ or malignant tumor in a polyp?");
        rule.setReason("A de novo (frank) in situ or malignant adenocarcinoma and an in situ or malignant tumor in a polyp are a single primary.");
        _rules.add(rule);

        //M16 - Multiple in situ and/or malignant polyps are a single primary.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M16") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                List<String> insituOrMalignant = Arrays.asList(MphConstants.INSITU, MphConstants.MALIGNANT);
                if (insituOrMalignant.containsAll(Arrays.asList(i1.getBehavior(), i2.getBehavior())) && MphConstants.POLYP.containsAll(Arrays.asList(i1.getHistology(), i2.getHistology())))
                    result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);
                return result;
            }
        };
        rule.setQuestion("Are there multiple in situ and/or malignant polyps?");
        rule.setReason("Multiple in situ and/or malignant polyps are a single primary.");
        rule.getNotes().add("Includes all combinations of adenomatous, tubular, villous, and tubulovillous adenomas or polyps.");
        _rules.add(rule);

        //M17 - Abstract multiple primaries when separate/non-contiguous tumors are two or more different subtypes/variants in Column 2, Table 3-23
        rule = new MphRule(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M17") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                Map<String, String> map1 = MphConstants.OTHER_SITES_2023_TABLE_SUBTYPES_FOR_SITE.get(i1.getPrimarySite());
                Map<String, String> map2 = MphConstants.OTHER_SITES_2023_TABLE_SUBTYPES_FOR_SITE.get(i2.getPrimarySite());
                if (map1 != null && map2 != null) {
                    String h1 = i1.getHistology();
                    String icd1 = i1.getIcdCode();
                    String h2 = i2.getHistology();
                    String icd2 = i2.getIcdCode();
                    String subtype1 = map1.containsKey(h1) ? map1.get(h1) : map1.get(icd1);
                    String subtype2 = map2.containsKey(h2) ? map2.get(h2) : map2.get(icd2);
                    if (subtype1 != null && subtype2 != null && !subtype1.contains(subtype2) && !subtype2.contains(subtype1))
                        result.setFinalResult(MphUtils.MpResult.MULTIPLE_PRIMARIES);
                }
                return result;
            }
        };
        rule.setQuestion("Are separate/non-contiguous tumors two or more different subtypes/variants in Column 2, Tables 3-23 in the Site-group Instructions?");
        rule.setReason("Abstract multiple primaries when separate/non-contiguous tumors are two or more different subtypes/variants in Column 2, Tables 3-23 in the Site-group Instructions.");
        rule.getNotes().add("The tumors may be subtypes/variants of the same or different NOS histologies:");
        rule.getNotes().add(
                "  - Same NOS: Micropapillary carcinoma of stomach 8265/3 and mucinous adenocarcinoma of stomach 8480/3 are both subtypes of adenocarcinoma NOS of stomach but are distinctly different histologies. Abstract multiple primaries.");
        rule.getNotes().add(
                "  - Different NOS: Myxofibrosarcoma 8811/3 is a subtype/variant of fibrosarcoma NOS 8810/3; myxoid liposarcoma 8852/3 is a subtype of liposarcoma NOS 8850/3. They are distinctly different histologies. Abstract multiple primaries.");
        _rules.add(rule);

        //M18 Abstract a single primary when synchronous, separate/non-contiguous tumors are on the same row in Table 3-23.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M18") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                Map<String, String> map1 = MphConstants.OTHER_SITES_2023_TABLE_ROWS_FOR_SITE.get(i1.getPrimarySite());
                Map<String, String> map2 = MphConstants.OTHER_SITES_2023_TABLE_ROWS_FOR_SITE.get(i2.getPrimarySite());
                if (map1 != null && map1.equals(map2)) {
                    String h1 = i1.getHistology();
                    String icd1 = i1.getIcdCode();
                    String h2 = i2.getHistology();
                    String icd2 = i2.getIcdCode();
                    String row1 = map1.containsKey(h1) ? map1.get(h1) : map1.get(icd1);
                    String row2 = map2.containsKey(h2) ? map2.get(h2) : map2.get(icd2);
                    if (GroupUtility.sameHistologies(icd1, icd2) || (row1 != null && row1.equals(row2))) {
                        int sixtyDaysApart = GroupUtility.verifyDaysApart(i1, i2, 60);
                        if (MphConstants.DATE_VERIFY_UNKNOWN == sixtyDaysApart) {
                            result.setPotentialResult(MpResult.SINGLE_PRIMARY);
                            result.setMessageUnknownDiagnosisDate(this.getStep(), this.getGroupName());
                        }
                        else if (MphConstants.DATE_VERIFY_WITHIN == sixtyDaysApart)
                            result.setFinalResult(MphUtils.MpResult.SINGLE_PRIMARY);
                    }
                }
                return result;
            }
        };
        rule.setQuestion("Are synchronous, separate/non-contiguous tumors on the same row in Tables 3-23 in the Site-group Instructions?");
        rule.setReason("Abstract a single primary when synchronous, separate/non-contiguous tumors are on the same row in Tables 3-23 in the Site-group Instructions.");
        rule.getNotes().add("The same row means the tumors are:");
        rule.getNotes().add("  - The same histology (same four-digit ICD-O code; see exception) OR");
        rule.getNotes().add(
                "    - EXCEPTION: Invasive encapsulated follicular variant of papillary thyroid carcinoma and Infiltrative follicular variant of papillary thyroid carcinoma share a histology code (8340) but are distinctly different entities. They are on separate rows of the table. Continue through the rules.");
        rule.getNotes().add("  - One is the preferred term and the other is a synonym for the preferred term (indented under the preferred term) OR");
        rule.getNotes().add("  - An NOS and the other is a subtype/variant of that NOS");
        _rules.add(rule);

        //M19 - Abstract multiple primaries when separate/non-contiguous tumors are on multiple rows in Table 2-23.
        rule = new MphRule(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M19") {
            @Override
            public TempRuleResult apply(MphInput i1, MphInput i2, RuleExecutionContext context) {
                TempRuleResult result = new TempRuleResult();
                Map<String, String> map1 = MphConstants.OTHER_SITES_2023_TABLE_ROWS_FOR_SITE.get(i1.getPrimarySite());
                Map<String, String> map2 = MphConstants.OTHER_SITES_2023_TABLE_ROWS_FOR_SITE.get(i2.getPrimarySite());
                String h1 = i1.getHistology();
                String icd1 = i1.getIcdCode();
                String h2 = i2.getHistology();
                String icd2 = i2.getIcdCode();
                //If they are same code, no need to check if they are in different rows.
                if (GroupUtility.sameHistologies(icd1, icd2))
                    return result;

                String row1 = null;
                if (map1 != null)
                    row1 = map1.containsKey(h1) ? map1.get(h1) : map1.get(icd1);
                if (row1 == null && MphConstants.OTHER_SITES_2023_TABLE_2.contains(h1))
                    row1 = h1 + " in Table 2";

                String row2 = null;
                if (map2 != null)
                    row2 = map2.containsKey(h2) ? map2.get(h2) : map2.get(icd2);
                if (row2 == null && MphConstants.OTHER_SITES_2023_TABLE_2.contains(h2))
                    row2 = h2 + " in Table 2";

                if (row1 == null || row2 == null) {
                    result.setFinalResult(MpResult.QUESTIONABLE);
                    result.setMessageNotInTable(this.getStep(), this.getGroupName(), row1, row2, icd1, icd2);
                }
                else if (!row1.equals(row2))
                    result.setFinalResult(MpResult.MULTIPLE_PRIMARIES);

                return result;
            }
        };
        rule.setQuestion("Are separate/non-contiguous tumors on different rows in Tables 2-23 in the Site-group Instructions?");
        rule.setReason("Abstract multiple primaries when separate/non-contiguous tumors are on different rows in Tables 2-23 in the Site-group Instructions.");
        rule.getNotes().add("Timing is irrelevant.");
        rule.getNotes().add("Each row in the table is a distinctly different histology.");
        rule.getNotes().add("  - Histologies can be in any column; however, the histologies must be on different rows.");
        rule.getNotes().add(
                "Abstract multiple primaries when separate tumors are Invasive encapsulated follicular variant of papillary thyroid carcinoma (IEFVPTC) and Infiltrative follicular variant of papillary thyroid carcinoma (both coded 8340). They are on different rows of Table 12.");
        _rules.add(rule);

        //M20 - An invasive tumor following an in situ tumor more than 60 days after diagnosis is a multiple primary.
        rule = new MpRuleInvasiveAfterInsituGreaterThan60Days(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M20");
        rule.setQuestion("Was an invasive tumor diagnosed more than 60 days after an in situ tumor?");
        rule.setReason("Abstract multiple primaries when an invasive tumor occurs more than 60 days after an in situ tumor.");
        rule.getNotes().add("The rules are hierarchical. Only use this rule when none of the previous rules apply.");
        rule.getNotes().add("Abstract both the invasive and in situ tumors.");
        _rules.add(rule);

        //M21- Tumors that do not meet any of the criteria are abstracted as a single primary.
        rule = new MpRuleNoCriteriaSatisfied(MphConstants.SOLID_TUMOR_2023_OTHER_SITES, "M21");
        rule.setReason("Abstract a single primary when none of the previous rules apply.");
        rule.getNotes().add("Use this rule as a last resort. Please confirm that you have not overlooked an applicable rule.");
        rule.getNotes().add("When an invasive tumor follows an in situ tumor within 60 days, abstract a single primary.");
        _rules.add(rule);
    }

    @Override
    public boolean isApplicable(String primarySite, String histology, String behavior, int year) {
        if (GroupUtility.isContained(GroupUtility.computeRange(_histExclusions, false), Integer.parseInt(histology)) || !_behavInclusions.contains(behavior) || !GroupUtility.isContained(
                GroupUtility.computeRange(_yearInclusions, false), year) || !GroupUtility.validateProperties(primarySite, histology, behavior, year))
            return false;

        List<MphGroup> specificGroups = new ArrayList<>();
        specificGroups.add(new Mp2007HeadAndNeckGroup());
        specificGroups.add(new Mp2007ColonGroup());
        specificGroups.add(new Mp2007LungGroup());
        specificGroups.add(new Mp2007MelanomaGroup());
        specificGroups.add(new Mp2007BreastGroup());
        specificGroups.add(new Mp2007KidneyGroup());
        specificGroups.add(new Mp2007UrinaryGroup());
        specificGroups.add(new Mp2007BenignBrainGroup());
        specificGroups.add(new Mp2007MalignantBrainGroup());

        specificGroups.add(new Mp2018BreastGroup());
        specificGroups.add(new Mp2018ColonGroup());
        specificGroups.add(new Mp2018HeadAndNeckGroup());
        specificGroups.add(new Mp2018KidneyGroup());
        specificGroups.add(new Mp2018LungGroup());
        specificGroups.add(new Mp2018MalignantCNSAndPeripheralNervesGroup());
        specificGroups.add(new Mp2018NonMalignantCNSTumorsGroup());
        specificGroups.add(new Mp2018UrinarySitesGroup());

        specificGroups.add(new Mp2021CutaneousMelanomaGroup());

        for (MphGroup group : specificGroups) {
            if (group.isApplicable(primarySite, histology, behavior, year))
                return false;
        }
        return true;
    }
}
