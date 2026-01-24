package com.neurohis.philhealth.pndf

/**
 * Sample PNDF data for initial database population.
 * In production, this would be loaded from PhilHealth's official PNDF Excel/JSON.
 */
object PNDFSampleData {
    
    val drugs = listOf(
        PNDFDrug(
            pndfCode = "DR-00001",
            genericName = "Paracetamol",
            brandEquivalents = listOf("Biogesic", "Tempra", "Calpol", "Tylenol"),
            strengthForms = listOf("500mg tablet", "250mg/5ml syrup", "125mg/5ml drops"),
            therapeuticCategory = "Analgesics",
            therapeuticSubcategory = "Non-opioid",
            maxReimbursablePrice = 2.50,
            unitOfMeasure = "tablet",
            isEssentialDrug = true,
            isControlled = false,
            requiresSpecialAuth = false,
            route = "oral",
            atcCode = "N02BE01",
            searchTerms = "paracetamol biogesic tempra calpol tylenol analgesic pain fever"
        ),
        PNDFDrug(
            pndfCode = "DR-00002",
            genericName = "Co-amoxiclav",
            brandEquivalents = listOf("Augmentin", "Clavamox", "Clavam", "Co-Amoxin"),
            strengthForms = listOf("625mg tablet", "1g IV", "457mg/5ml suspension"),
            therapeuticCategory = "Antibiotics",
            therapeuticSubcategory = "Penicillins with beta-lactamase inhibitor",
            maxReimbursablePrice = 45.00,
            unitOfMeasure = "tablet",
            isEssentialDrug = true,
            isControlled = false,
            requiresSpecialAuth = false,
            route = "oral",
            atcCode = "J01CR02",
            searchTerms = "co-amoxiclav augmentin clavamox amoxicillin clavulanic antibiotic"
        ),
        PNDFDrug(
            pndfCode = "DR-00003",
            genericName = "Amlodipine",
            brandEquivalents = listOf("Norvasc", "Amvasc", "Amlod"),
            strengthForms = listOf("5mg tablet", "10mg tablet"),
            therapeuticCategory = "Cardiovascular",
            therapeuticSubcategory = "Calcium channel blockers",
            maxReimbursablePrice = 8.00,
            unitOfMeasure = "tablet",
            isEssentialDrug = true,
            isControlled = false,
            requiresSpecialAuth = false,
            route = "oral",
            atcCode = "C08CA01",
            searchTerms = "amlodipine norvasc amvasc hypertension blood pressure ccb"
        ),
        PNDFDrug(
            pndfCode = "DR-00004",
            genericName = "Metformin",
            brandEquivalents = listOf("Glucophage", "Glycomet", "Diabex"),
            strengthForms = listOf("500mg tablet", "850mg tablet", "1000mg tablet"),
            therapeuticCategory = "Antidiabetics",
            therapeuticSubcategory = "Biguanides",
            maxReimbursablePrice = 5.00,
            unitOfMeasure = "tablet",
            isEssentialDrug = true,
            isControlled = false,
            requiresSpecialAuth = false,
            route = "oral",
            atcCode = "A10BA02",
            searchTerms = "metformin glucophage glycomet diabetes blood sugar"
        ),
        PNDFDrug(
            pndfCode = "DR-00005",
            genericName = "Losartan",
            brandEquivalents = listOf("Cozaar", "Lifezar", "Angiazem"),
            strengthForms = listOf("50mg tablet", "100mg tablet"),
            therapeuticCategory = "Cardiovascular",
            therapeuticSubcategory = "ARBs",
            maxReimbursablePrice = 12.00,
            unitOfMeasure = "tablet",
            isEssentialDrug = true,
            isControlled = false,
            requiresSpecialAuth = false,
            route = "oral",
            atcCode = "C09CA01",
            searchTerms = "losartan cozaar lifezar hypertension arb angiotensin"
        ),
        PNDFDrug(
            pndfCode = "DR-00006",
            genericName = "Omeprazole",
            brandEquivalents = listOf("Prilosec", "Losec", "Omepral"),
            strengthForms = listOf("20mg capsule", "40mg capsule"),
            therapeuticCategory = "Gastrointestinal",
            therapeuticSubcategory = "Proton pump inhibitors",
            maxReimbursablePrice = 15.00,
            unitOfMeasure = "capsule",
            isEssentialDrug = true,
            isControlled = false,
            requiresSpecialAuth = false,
            route = "oral",
            atcCode = "A02BC01",
            searchTerms = "omeprazole prilosec losec ppi acid reflux gerd ulcer"
        ),
        PNDFDrug(
            pndfCode = "DR-00007",
            genericName = "Salbutamol",
            brandEquivalents = listOf("Ventolin", "Asmalin", "Broncovaleas"),
            strengthForms = listOf("100mcg/dose inhaler", "2mg tablet", "2mg/5ml syrup"),
            therapeuticCategory = "Respiratory",
            therapeuticSubcategory = "Beta-2 agonists",
            maxReimbursablePrice = 350.00,
            unitOfMeasure = "inhaler",
            isEssentialDrug = true,
            isControlled = false,
            requiresSpecialAuth = false,
            route = "inhalation",
            atcCode = "R03AC02",
            searchTerms = "salbutamol ventolin asmalin asthma bronchodilator inhaler"
        ),
        PNDFDrug(
            pndfCode = "DR-00008",
            genericName = "Atorvastatin",
            brandEquivalents = listOf("Lipitor", "Atorva", "Storvas"),
            strengthForms = listOf("10mg tablet", "20mg tablet", "40mg tablet"),
            therapeuticCategory = "Cardiovascular",
            therapeuticSubcategory = "Statins",
            maxReimbursablePrice = 25.00,
            unitOfMeasure = "tablet",
            isEssentialDrug = false,
            isControlled = false,
            requiresSpecialAuth = false,
            route = "oral",
            atcCode = "C10AA05",
            searchTerms = "atorvastatin lipitor statin cholesterol"
        )
    )
}
