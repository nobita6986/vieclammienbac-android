package vn.com.vieclammienbac.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class PublicJobLaborTypeSummary(
    val laborTypeKey: String,
    val displayName: String,
    val jobCount: Int? = null
)

data class PublicJobCompensationSection(
    val baseSalaryVnd: String?,
    val baseSalaryConditions: String?,
    val attendanceBonusVnd: String?,
    val attendanceBonusConditions: String?,
    val livingAllowanceVnd: String?,
    val livingAllowanceConditions: String?,
    val seniorityAllowanceVnd: String?,
    val seniorityAllowanceConditions: String?,
    val eyesightAllowanceVnd: String?,
    val eyesightAllowanceConditions: String?,
    val otherAllowanceText: String?,
    val averageIncomeMinVnd: String?,
    val averageIncomeMaxVnd: String?,
    val salaryPaymentSchedule: String?,
    val salaryAdvanceAvailable: Boolean,
    val salaryAdvanceAmountVnd: String?,
    val salaryAdvanceSchedule: String?,
    val weeklySalaryAvailable: Boolean,
    val weeklySalaryPaymentSchedule: String?,
    val dayShift8hVnd: String?,
    val dayShift11hVnd: String?,
    val nightShift8hVnd: String?,
    val nightShift11hVnd: String?,
    val sundayDay11hVnd: String?,
    val sundayNight11hVnd: String?,
    val holidayDay11hVnd: String?,
    val holidayNight11hVnd: String?,
    val ppeProvided: Boolean,
    val ppeDetails: String?,
    val otherBenefits: String?
)

data class PublicJobDocumentsSection(
    val requireOriginalCccdAndCopy: Boolean,
    val requireCertifiedResume: Boolean,
    val requireHealthCertificateWithin6Months: Boolean,
    val requirePhoto3x4: Boolean,
    val requireDegreeOrCertificate: Boolean,
    val requireSocialInsuranceBook: Boolean,
    val requireOtherDocuments: Boolean,
    val otherDocumentsText: String?
)

data class PublicJobDetailCandidateViewModel(
    val ageFromDisplay: String,
    val ageToDisplay: String,
    val ageRangeDisplay: String,
    val genderDisplay: String,
    val minimumEducationDisplay: String,
    val experienceRequiredDisplay: String,
    val experienceDetailsDisplay: String,
    val acceptsFormerWorkersDisplay: String,
    val entryTestFormatDisplay: String,
    val otherRequirementsDisplay: String
)

data class PublicJobDetailCompensationViewModel(
    val baseSalaryVndDisplay: String,
    val baseSalaryConditionsDisplay: String,
    val attendanceBonusVndDisplay: String,
    val attendanceBonusConditionsDisplay: String,
    val livingAllowanceVndDisplay: String,
    val livingAllowanceConditionsDisplay: String,
    val seniorityAllowanceVndDisplay: String,
    val seniorityAllowanceConditionsDisplay: String,
    val eyesightAllowanceVndDisplay: String,
    val eyesightAllowanceConditionsDisplay: String,
    val otherAllowanceTextDisplay: String,
    val averageIncomeMinVndDisplay: String,
    val averageIncomeMaxVndDisplay: String,
    val incomeRangeDisplay: String,
    val salaryPaymentScheduleDisplay: String,
    val salaryAdvanceAvailableDisplay: String,
    val salaryAdvanceAmountVndDisplay: String,
    val salaryAdvanceScheduleDisplay: String,
    val weeklySalaryAvailableDisplay: String,
    val weeklySalaryPaymentScheduleDisplay: String,
    val dayShift8hVndDisplay: String,
    val dayShift11hVndDisplay: String,
    val nightShift8hVndDisplay: String,
    val nightShift11hVndDisplay: String,
    val sundayDay11hVndDisplay: String,
    val sundayNight11hVndDisplay: String,
    val holidayDay11hVndDisplay: String,
    val holidayNight11hVndDisplay: String,
    val ppeProvidedDisplay: String,
    val ppeDetailsDisplay: String,
    val otherBenefitsDisplay: String
)

data class PublicJobDetailDocumentsViewModel(
    val requireOriginalCccdAndCopy: Boolean,
    val requireOriginalCccdAndCopyDisplay: String,
    val requireCertifiedResume: Boolean,
    val requireCertifiedResumeDisplay: String,
    val requireHealthCertificateWithin6Months: Boolean,
    val requireHealthCertificateWithin6MonthsDisplay: String,
    val requirePhoto3x4: Boolean,
    val requirePhoto3x4Display: String,
    val requireDegreeOrCertificate: Boolean,
    val requireDegreeOrCertificateDisplay: String,
    val requireSocialInsuranceBook: Boolean,
    val requireSocialInsuranceBookDisplay: String,
    val requireOtherDocuments: Boolean,
    val requireOtherDocumentsDisplay: String,
    val otherDocumentsTextDisplay: String
)

internal class PublicContractValidationException(
    reason: String
) : IllegalArgumentException(reason)

internal object PublicJobsSchemaHelper {
    const val AGE_MIN = 15
    const val AGE_MAX = 70
    const val MAX_EXPECTED_HEADCOUNT = 1_000_000
    const val UNPROVIDED_LABEL = "Chưa cung cấp"

    private val VIETNAM_TIMEZONE: TimeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    private val UUID_PATTERN = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    )
    private val VND_STRING_PATTERN = Regex("^(0|[1-9][0-9]*)$")
    val LABOR_TYPE_KEY_PATTERN = Regex("^[A-Za-z0-9][A-Za-z0-9_]{0,63}$")
    val LOCATION_CODE_PATTERN = Regex("^[A-Za-z0-9][A-Za-z0-9_-]{0,63}$")
    private val ISO_TIMESTAMP_PATTERN = Regex(
        "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(?:\\.\\d{1,9})?(?:Z|[+-]\\d{2}:\\d{2})$"
    )
    private val MAX_SAFE_VND = BigInteger.valueOf(9_007_199_254_740_991L)

    val ENVIRONMENT_TYPE_LABELS: Map<String, String> = mapOf(
        "CLEAN_ROOM" to "Phòng sạch",
        "NORMAL_ROOM" to "Phòng thường",
        "SEMI_CLEAN_ROOM" to "Phòng bán sạch"
    )

    val WORK_POSTURE_LABELS: Map<String, String> = mapOf(
        "STANDING" to "Đứng",
        "SITTING" to "Ngồi"
    )

    val SHIFT_PATTERN_LABELS: Map<String, String> = mapOf(
        "DAY_ONLY" to "Chuyên ngày",
        "TWO_SHIFTS" to "Hai ca",
        "THREE_SHIFTS" to "Ba ca",
        "OTHER" to "Khác"
    )

    val GENDER_REQUIREMENT_LABELS: Map<String, String> = mapOf(
        "FEMALE" to "Nữ",
        "MALE" to "Nam",
        "ANY" to "Nam/Nữ"
    )

    val EDUCATION_REQUIREMENT_LABELS: Map<String, String> = mapOf(
        "SECONDARY" to "THCS (Cấp 2)",
        "HIGH_SCHOOL" to "THPT (Cấp 3)",
        "NONE" to "Không yêu cầu"
    )

    private val LABOR_TYPE_KEYS = setOf("labor_type_key", "display_name")

    private val COMPENSATION_KEYS = setOf(
        "base_salary_vnd",
        "base_salary_conditions",
        "attendance_bonus_vnd",
        "attendance_bonus_conditions",
        "living_allowance_vnd",
        "living_allowance_conditions",
        "seniority_allowance_vnd",
        "seniority_allowance_conditions",
        "eyesight_allowance_vnd",
        "eyesight_allowance_conditions",
        "other_allowance_text",
        "average_income_min_vnd",
        "average_income_max_vnd",
        "salary_payment_schedule",
        "salary_advance_available",
        "salary_advance_amount_vnd",
        "salary_advance_schedule",
        "weekly_salary_available",
        "weekly_salary_payment_schedule",
        "day_shift_8h_vnd",
        "day_shift_11h_vnd",
        "night_shift_8h_vnd",
        "night_shift_11h_vnd",
        "sunday_day_11h_vnd",
        "sunday_night_11h_vnd",
        "holiday_day_11h_vnd",
        "holiday_night_11h_vnd",
        "ppe_provided",
        "ppe_details",
        "other_benefits"
    )

    private val DOCUMENTS_KEYS = setOf(
        "require_original_cccd_and_copy",
        "require_certified_resume",
        "require_health_certificate_within_6_months",
        "require_photo_3x4",
        "require_degree_or_certificate",
        "require_social_insurance_book",
        "require_other_documents",
        "other_documents_text"
    )

    fun formatText(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isNotEmpty()) trimmed else UNPROVIDED_LABEL
    }

    fun formatVnd(canonicalVnd: String?): String {
        val trimmed = canonicalVnd?.trim().orEmpty()
        if (trimmed.isEmpty() || !VND_STRING_PATTERN.matches(trimmed)) {
            return UNPROVIDED_LABEL
        }
        if (trimmed == "0") {
            return "0 đ"
        }
        val parsed = runCatching { BigInteger(trimmed) }.getOrNull() ?: return UNPROVIDED_LABEL
        if (parsed <= BigInteger.ZERO) return "0 đ"
        val nf = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
        return "${nf.format(parsed)} đ"
    }

    fun formatHeadcount(headcount: Int?): String {
        if (headcount == null || headcount < 0) return UNPROVIDED_LABEL
        val nf = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
        return "${nf.format(headcount)} người"
    }

    fun formatAgeBound(age: Int?): String {
        if (age == null || age < AGE_MIN || age > AGE_MAX) return UNPROVIDED_LABEL
        return "$age tuổi"
    }

    fun formatAgeRange(ageMin: Int?, ageMax: Int?): String {
        val hasMin = ageMin != null && ageMin in AGE_MIN..AGE_MAX
        val hasMax = ageMax != null && ageMax in AGE_MIN..AGE_MAX
        return when {
            hasMin && hasMax -> if (ageMin == ageMax) "$ageMin tuổi" else "$ageMin – $ageMax tuổi"
            hasMin -> "Từ $ageMin tuổi"
            hasMax -> "Đến $ageMax tuổi"
            else -> UNPROVIDED_LABEL
        }
    }

    fun formatIncomeRange(minVnd: String?, maxVnd: String?): String {
        val minFormatted = formatVnd(minVnd)
        val maxFormatted = formatVnd(maxVnd)
        val hasMin = minFormatted != UNPROVIDED_LABEL
        val hasMax = maxFormatted != UNPROVIDED_LABEL
        return when {
            hasMin && hasMax -> if (minFormatted == maxFormatted) minFormatted else "$minFormatted – $maxFormatted"
            hasMin -> "Từ $minFormatted"
            hasMax -> "Đến $maxFormatted"
            else -> UNPROVIDED_LABEL
        }
    }

    fun formatTimestampVi(isoUtc: String?): String {
        val trimmed = isoUtc?.trim().orEmpty()
        if (trimmed.isEmpty()) return UNPROVIDED_LABEL
        val normalized = trimmed.replace(Regex("\\.(\\d{1,9})(?=Z|[+-])")) { match ->
            "." + match.groupValues[1].take(3).padEnd(3, '0')
        }
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX"
        )
        for (pattern in patterns) {
            val parser = SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
                if (pattern.endsWith("'Z'")) {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
            }
            val parsedDate = runCatching { parser.parse(normalized) }.getOrNull()
            if (parsedDate != null) {
                val outFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).apply {
                    timeZone = VIETNAM_TIMEZONE
                }
                return outFmt.format(parsedDate)
            }
        }
        return trimmed
    }

    fun formatEnvironmentTypes(environmentTypes: List<String>): String {
        return if (environmentTypes.isNotEmpty()) {
            environmentTypes.joinToString(", ") { code ->
                ENVIRONMENT_TYPE_LABELS[code] ?: code
            }
        } else {
            UNPROVIDED_LABEL
        }
    }

    fun formatWorkPostures(workPostures: List<String>): String {
        return if (workPostures.isNotEmpty()) {
            workPostures.joinToString(", ") { code ->
                WORK_POSTURE_LABELS[code] ?: code
            }
        } else {
            UNPROVIDED_LABEL
        }
    }

    fun formatLaborTypes(laborTypes: List<PublicJobLaborTypeSummary>): String {
        return if (laborTypes.isNotEmpty()) {
            laborTypes.joinToString(", ") { it.displayName }
        } else {
            UNPROVIDED_LABEL
        }
    }

    fun toDetailCandidateViewModel(candidate: PublicJobCandidate): PublicJobDetailCandidateViewModel {
        val cleanGenderOverride = candidate.genderLabel.trim().takeIf { it.isNotEmpty() }
        return PublicJobDetailCandidateViewModel(
            ageFromDisplay = formatAgeBound(candidate.ageMin),
            ageToDisplay = formatAgeBound(candidate.ageMax),
            ageRangeDisplay = formatAgeRange(candidate.ageMin, candidate.ageMax),
            genderDisplay = cleanGenderOverride
                ?: GENDER_REQUIREMENT_LABELS[candidate.genderRequirement]
                ?: UNPROVIDED_LABEL,
            minimumEducationDisplay = EDUCATION_REQUIREMENT_LABELS[candidate.educationRequirement]
                ?: UNPROVIDED_LABEL,
            experienceRequiredDisplay = if (candidate.experienceRequired) "Có" else "Không",
            experienceDetailsDisplay = if (candidate.experienceRequired) {
                formatText(candidate.experienceDetails)
            } else {
                "Không yêu cầu kinh nghiệm"
            },
            acceptsFormerWorkersDisplay = if (candidate.acceptFormerCustomerWorkers) {
                "Có nhận"
            } else {
                "Không nhận"
            },
            entryTestFormatDisplay = formatText(candidate.entryAssessmentText),
            otherRequirementsDisplay = formatText(candidate.otherRequirementsText)
        )
    }

    fun toDetailCompensationViewModel(
        compensation: PublicJobCompensationSection
    ): PublicJobDetailCompensationViewModel {
        return PublicJobDetailCompensationViewModel(
            baseSalaryVndDisplay = formatVnd(compensation.baseSalaryVnd),
            baseSalaryConditionsDisplay = formatText(compensation.baseSalaryConditions),
            attendanceBonusVndDisplay = formatVnd(compensation.attendanceBonusVnd),
            attendanceBonusConditionsDisplay = formatText(compensation.attendanceBonusConditions),
            livingAllowanceVndDisplay = formatVnd(compensation.livingAllowanceVnd),
            livingAllowanceConditionsDisplay = formatText(compensation.livingAllowanceConditions),
            seniorityAllowanceVndDisplay = formatVnd(compensation.seniorityAllowanceVnd),
            seniorityAllowanceConditionsDisplay = formatText(compensation.seniorityAllowanceConditions),
            eyesightAllowanceVndDisplay = formatVnd(compensation.eyesightAllowanceVnd),
            eyesightAllowanceConditionsDisplay = formatText(compensation.eyesightAllowanceConditions),
            otherAllowanceTextDisplay = formatText(compensation.otherAllowanceText),
            averageIncomeMinVndDisplay = formatVnd(compensation.averageIncomeMinVnd),
            averageIncomeMaxVndDisplay = formatVnd(compensation.averageIncomeMaxVnd),
            incomeRangeDisplay = formatIncomeRange(
                compensation.averageIncomeMinVnd,
                compensation.averageIncomeMaxVnd
            ),
            salaryPaymentScheduleDisplay = formatText(compensation.salaryPaymentSchedule),
            salaryAdvanceAvailableDisplay = if (compensation.salaryAdvanceAvailable) "Có" else "Không",
            salaryAdvanceAmountVndDisplay = if (compensation.salaryAdvanceAvailable) {
                formatVnd(compensation.salaryAdvanceAmountVnd)
            } else {
                UNPROVIDED_LABEL
            },
            salaryAdvanceScheduleDisplay = if (compensation.salaryAdvanceAvailable) {
                formatText(compensation.salaryAdvanceSchedule)
            } else {
                UNPROVIDED_LABEL
            },
            weeklySalaryAvailableDisplay = if (compensation.weeklySalaryAvailable) "Có" else "Không",
            weeklySalaryPaymentScheduleDisplay = if (compensation.weeklySalaryAvailable) {
                formatText(compensation.weeklySalaryPaymentSchedule)
            } else {
                UNPROVIDED_LABEL
            },
            dayShift8hVndDisplay = formatVnd(compensation.dayShift8hVnd),
            dayShift11hVndDisplay = formatVnd(compensation.dayShift11hVnd),
            nightShift8hVndDisplay = formatVnd(compensation.nightShift8hVnd),
            nightShift11hVndDisplay = formatVnd(compensation.nightShift11hVnd),
            sundayDay11hVndDisplay = formatVnd(compensation.sundayDay11hVnd),
            sundayNight11hVndDisplay = formatVnd(compensation.sundayNight11hVnd),
            holidayDay11hVndDisplay = formatVnd(compensation.holidayDay11hVnd),
            holidayNight11hVndDisplay = formatVnd(compensation.holidayNight11hVnd),
            ppeProvidedDisplay = if (compensation.ppeProvided) "Có cấp phát" else "Không",
            ppeDetailsDisplay = formatText(compensation.ppeDetails),
            otherBenefitsDisplay = formatText(compensation.otherBenefits)
        )
    }

    fun toDetailDocumentsViewModel(
        documents: PublicJobDocumentsSection
    ): PublicJobDetailDocumentsViewModel {
        val docRequiredLabel: (Boolean) -> String = { required ->
            if (required) "Có yêu cầu" else "Không"
        }
        return PublicJobDetailDocumentsViewModel(
            requireOriginalCccdAndCopy = documents.requireOriginalCccdAndCopy,
            requireOriginalCccdAndCopyDisplay = docRequiredLabel(documents.requireOriginalCccdAndCopy),
            requireCertifiedResume = documents.requireCertifiedResume,
            requireCertifiedResumeDisplay = docRequiredLabel(documents.requireCertifiedResume),
            requireHealthCertificateWithin6Months = documents.requireHealthCertificateWithin6Months,
            requireHealthCertificateWithin6MonthsDisplay = docRequiredLabel(
                documents.requireHealthCertificateWithin6Months
            ),
            requirePhoto3x4 = documents.requirePhoto3x4,
            requirePhoto3x4Display = docRequiredLabel(documents.requirePhoto3x4),
            requireDegreeOrCertificate = documents.requireDegreeOrCertificate,
            requireDegreeOrCertificateDisplay = docRequiredLabel(documents.requireDegreeOrCertificate),
            requireSocialInsuranceBook = documents.requireSocialInsuranceBook,
            requireSocialInsuranceBookDisplay = docRequiredLabel(documents.requireSocialInsuranceBook),
            requireOtherDocuments = documents.requireOtherDocuments,
            requireOtherDocumentsDisplay = docRequiredLabel(documents.requireOtherDocuments),
            otherDocumentsTextDisplay = if (documents.requireOtherDocuments) {
                formatText(documents.otherDocumentsText)
            } else {
                "Không yêu cầu giấy tờ khác"
            }
        )
    }

    fun parseEnvironmentTypesArray(envArr: JSONArray?): List<String> {
        if (envArr == null) throw PublicContractValidationException("environment_types phải là mảng.")
        if (envArr.length() > ENVIRONMENT_TYPE_LABELS.size) {
            throw PublicContractValidationException("environment_types vượt quá số lượng tối đa.")
        }
        val environmentTypes = ArrayList<String>(envArr.length())
        val seenEnv = HashSet<String>()
        for (i in 0 until envArr.length()) {
            val raw = envArr.opt(i) as? String
                ?: throw PublicContractValidationException("environment_types[$i] phải là chuỗi.")
            val trimmed = raw.trim()
            if (trimmed !in ENVIRONMENT_TYPE_LABELS.keys || !seenEnv.add(trimmed)) {
                throw PublicContractValidationException("environment_types[$i] không hợp lệ hoặc bị trùng.")
            }
            environmentTypes.add(trimmed)
        }
        return environmentTypes
    }

    fun parseWorkPosturesArray(postureArr: JSONArray?): List<String> {
        if (postureArr == null) throw PublicContractValidationException("work_postures phải là mảng.")
        if (postureArr.length() > WORK_POSTURE_LABELS.size) {
            throw PublicContractValidationException("work_postures vượt quá số lượng tối đa.")
        }
        val workPostures = ArrayList<String>(postureArr.length())
        val seenPosture = HashSet<String>()
        for (i in 0 until postureArr.length()) {
            val raw = postureArr.opt(i) as? String
                ?: throw PublicContractValidationException("work_postures[$i] phải là chuỗi.")
            val trimmed = raw.trim()
            if (trimmed !in WORK_POSTURE_LABELS.keys || !seenPosture.add(trimmed)) {
                throw PublicContractValidationException("work_postures[$i] không hợp lệ hoặc bị trùng.")
            }
            workPostures.add(trimmed)
        }
        return workPostures
    }

    fun parseLaborTypesArray(laborArr: JSONArray?): List<PublicJobLaborTypeSummary> {
        if (laborArr == null) throw PublicContractValidationException("labor_types phải là mảng.")
        if (laborArr.length() == 0) {
            throw PublicContractValidationException("labor_types không được rỗng.")
        }
        val laborTypes = ArrayList<PublicJobLaborTypeSummary>(laborArr.length())
        val seenLaborKeys = HashSet<String>()
        for (i in 0 until laborArr.length()) {
            val ltObj = laborArr.optJSONObject(i)
                ?: throw PublicContractValidationException("labor_types[$i] phải là object.")
            requireExactKeys(ltObj, LABOR_TYPE_KEYS, "labor_types[$i]")
            val key = requireNonEmptyString(ltObj, "labor_type_key")
            if (!LABOR_TYPE_KEY_PATTERN.matches(key) || !seenLaborKeys.add(key)) {
                throw PublicContractValidationException("labor_type_key không hợp lệ hoặc bị trùng.")
            }
            val displayName = requireNonEmptyString(ltObj, "display_name")
            laborTypes.add(PublicJobLaborTypeSummary(laborTypeKey = key, displayName = displayName))
        }
        return laborTypes
    }

    fun parseCompensationSection(obj: JSONObject): PublicJobCompensationSection {
        requireExactKeys(obj, COMPENSATION_KEYS, "compensation")
        val baseSalaryVnd = requireNullableVndString(obj, "base_salary_vnd")
        val baseSalaryConditions = requireNullableNonEmptyString(obj, "base_salary_conditions")
        val attendanceBonusVnd = requireNullableVndString(obj, "attendance_bonus_vnd")
        val attendanceBonusConditions = requireNullableNonEmptyString(obj, "attendance_bonus_conditions")
        val livingAllowanceVnd = requireNullableVndString(obj, "living_allowance_vnd")
        val livingAllowanceConditions = requireNullableNonEmptyString(obj, "living_allowance_conditions")
        val seniorityAllowanceVnd = requireNullableVndString(obj, "seniority_allowance_vnd")
        val seniorityAllowanceConditions = requireNullableNonEmptyString(obj, "seniority_allowance_conditions")
        val eyesightAllowanceVnd = requireNullableVndString(obj, "eyesight_allowance_vnd")
        val eyesightAllowanceConditions = requireNullableNonEmptyString(obj, "eyesight_allowance_conditions")
        val otherAllowanceText = requireNullableNonEmptyString(obj, "other_allowance_text")
        val averageIncomeMinVnd = requireNullableVndString(obj, "average_income_min_vnd")
        val averageIncomeMaxVnd = requireNullableVndString(obj, "average_income_max_vnd")
        if (averageIncomeMinVnd != null && averageIncomeMaxVnd != null) {
            if (BigInteger(averageIncomeMaxVnd) < BigInteger(averageIncomeMinVnd)) {
                throw PublicContractValidationException("average_income_max_vnd nhỏ hơn average_income_min_vnd.")
            }
        }
        val salaryPaymentSchedule = requireNullableNonEmptyString(obj, "salary_payment_schedule")
        val salaryAdvanceAvailable = requireBoolean(obj, "salary_advance_available")
        val salaryAdvanceAmountVnd = requireNullableVndString(obj, "salary_advance_amount_vnd")
        val salaryAdvanceSchedule = requireNullableNonEmptyString(obj, "salary_advance_schedule")
        if (!salaryAdvanceAvailable && (salaryAdvanceAmountVnd != null || salaryAdvanceSchedule != null)) {
            throw PublicContractValidationException("salary_advance_available=false nhưng có thông tin ứng lương.")
        }
        val weeklySalaryAvailable = requireBoolean(obj, "weekly_salary_available")
        val weeklySalaryPaymentSchedule = requireNullableNonEmptyString(obj, "weekly_salary_payment_schedule")
        if (!weeklySalaryAvailable && weeklySalaryPaymentSchedule != null) {
            throw PublicContractValidationException("weekly_salary_available=false nhưng có lịch trả lương tuần.")
        }
        val dayShift8hVnd = requireNullableVndString(obj, "day_shift_8h_vnd")
        val dayShift11hVnd = requireNullableVndString(obj, "day_shift_11h_vnd")
        val nightShift8hVnd = requireNullableVndString(obj, "night_shift_8h_vnd")
        val nightShift11hVnd = requireNullableVndString(obj, "night_shift_11h_vnd")
        val sundayDay11hVnd = requireNullableVndString(obj, "sunday_day_11h_vnd")
        val sundayNight11hVnd = requireNullableVndString(obj, "sunday_night_11h_vnd")
        val holidayDay11hVnd = requireNullableVndString(obj, "holiday_day_11h_vnd")
        val holidayNight11hVnd = requireNullableVndString(obj, "holiday_night_11h_vnd")
        val ppeProvided = requireBoolean(obj, "ppe_provided")
        val ppeDetails = requireNullableNonEmptyString(obj, "ppe_details")
        val otherBenefits = requireNullableNonEmptyString(obj, "other_benefits")

        return PublicJobCompensationSection(
            baseSalaryVnd = baseSalaryVnd,
            baseSalaryConditions = baseSalaryConditions,
            attendanceBonusVnd = attendanceBonusVnd,
            attendanceBonusConditions = attendanceBonusConditions,
            livingAllowanceVnd = livingAllowanceVnd,
            livingAllowanceConditions = livingAllowanceConditions,
            seniorityAllowanceVnd = seniorityAllowanceVnd,
            seniorityAllowanceConditions = seniorityAllowanceConditions,
            eyesightAllowanceVnd = eyesightAllowanceVnd,
            eyesightAllowanceConditions = eyesightAllowanceConditions,
            otherAllowanceText = otherAllowanceText,
            averageIncomeMinVnd = averageIncomeMinVnd,
            averageIncomeMaxVnd = averageIncomeMaxVnd,
            salaryPaymentSchedule = salaryPaymentSchedule,
            salaryAdvanceAvailable = salaryAdvanceAvailable,
            salaryAdvanceAmountVnd = salaryAdvanceAmountVnd,
            salaryAdvanceSchedule = salaryAdvanceSchedule,
            weeklySalaryAvailable = weeklySalaryAvailable,
            weeklySalaryPaymentSchedule = weeklySalaryPaymentSchedule,
            dayShift8hVnd = dayShift8hVnd,
            dayShift11hVnd = dayShift11hVnd,
            nightShift8hVnd = nightShift8hVnd,
            nightShift11hVnd = nightShift11hVnd,
            sundayDay11hVnd = sundayDay11hVnd,
            sundayNight11hVnd = sundayNight11hVnd,
            holidayDay11hVnd = holidayDay11hVnd,
            holidayNight11hVnd = holidayNight11hVnd,
            ppeProvided = ppeProvided,
            ppeDetails = ppeDetails,
            otherBenefits = otherBenefits
        )
    }

    fun parseDocumentsSection(obj: JSONObject): PublicJobDocumentsSection {
        requireExactKeys(obj, DOCUMENTS_KEYS, "documents")
        val requireOriginalCccdAndCopy = requireBoolean(obj, "require_original_cccd_and_copy")
        val requireCertifiedResume = requireBoolean(obj, "require_certified_resume")
        val requireHealthCertificateWithin6Months = requireBoolean(obj, "require_health_certificate_within_6_months")
        val requirePhoto3x4 = requireBoolean(obj, "require_photo_3x4")
        val requireDegreeOrCertificate = requireBoolean(obj, "require_degree_or_certificate")
        val requireSocialInsuranceBook = requireBoolean(obj, "require_social_insurance_book")
        val requireOtherDocuments = requireBoolean(obj, "require_other_documents")
        val otherDocumentsText = requireNullableNonEmptyString(obj, "other_documents_text")

        if (requireOtherDocuments && otherDocumentsText == null) {
            throw PublicContractValidationException("require_other_documents=true nhưng thiếu other_documents_text.")
        }
        if (!requireOtherDocuments && otherDocumentsText != null) {
            throw PublicContractValidationException("require_other_documents=false nhưng other_documents_text khác null.")
        }

        return PublicJobDocumentsSection(
            requireOriginalCccdAndCopy = requireOriginalCccdAndCopy,
            requireCertifiedResume = requireCertifiedResume,
            requireHealthCertificateWithin6Months = requireHealthCertificateWithin6Months,
            requirePhoto3x4 = requirePhoto3x4,
            requireDegreeOrCertificate = requireDegreeOrCertificate,
            requireSocialInsuranceBook = requireSocialInsuranceBook,
            requireOtherDocuments = requireOtherDocuments,
            otherDocumentsText = otherDocumentsText
        )
    }

    fun requireExactKeys(obj: JSONObject, expectedKeys: Set<String>, label: String) {
        val actualKeys = HashSet<String>()
        val iter = obj.keys()
        while (iter.hasNext()) {
            actualKeys.add(iter.next())
        }
        if (actualKeys != expectedKeys) {
            throw PublicContractValidationException("Cấu trúc $label không khớp contract.")
        }
    }

    fun requireNonEmptyString(obj: JSONObject, key: String): String {
        if (!obj.has(key) || obj.isNull(key)) {
            throw PublicContractValidationException("Thiếu trường chuỗi bắt buộc $key.")
        }
        val raw = obj.opt(key)
        if (raw !is String) {
            throw PublicContractValidationException("Trường $key phải là kiểu String.")
        }
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            throw PublicContractValidationException("Trường $key không được rỗng.")
        }
        return trimmed
    }

    fun requireNullableNonEmptyString(obj: JSONObject, key: String): String? {
        if (!obj.has(key)) {
            throw PublicContractValidationException("Thiếu trường $key.")
        }
        if (obj.isNull(key)) {
            return null
        }
        val raw = obj.opt(key)
        if (raw !is String) {
            throw PublicContractValidationException("Trường $key phải là String hoặc null.")
        }
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return null
        }
        return trimmed
    }

    fun requireUuid(obj: JSONObject, key: String): String {
        val value = requireNonEmptyString(obj, key)
        if (!UUID_PATTERN.matches(value)) {
            throw PublicContractValidationException("Trường $key không đúng định dạng UUID.")
        }
        return value.lowercase(Locale.ROOT)
    }

    fun requireIsoTimestamp(obj: JSONObject, key: String): String {
        val value = requireNonEmptyString(obj, key)
        if (!ISO_TIMESTAMP_PATTERN.matches(value)) {
            throw PublicContractValidationException("Trường $key không đúng định dạng thời gian ISO.")
        }
        return value
    }

    fun requireBoolean(obj: JSONObject, key: String): Boolean {
        if (!obj.has(key) || obj.isNull(key)) {
            throw PublicContractValidationException("Thiếu trường boolean $key.")
        }
        val raw = obj.opt(key)
        if (raw !is Boolean) {
            throw PublicContractValidationException("Trường $key phải là kiểu Boolean.")
        }
        return raw
    }

    fun requirePositiveInt(obj: JSONObject, key: String, min: Int, max: Int): Int {
        return requireNullableInt(obj, key, min, max)
            ?: throw PublicContractValidationException("Trường $key không được null.")
    }

    fun requireNullableInt(obj: JSONObject, key: String, min: Int, max: Int): Int? {
        if (!obj.has(key)) {
            throw PublicContractValidationException("Thiếu trường $key.")
        }
        if (obj.isNull(key)) {
            return null
        }
        val raw = obj.opt(key)
        val intVal = when (raw) {
            is Int -> raw
            is Long -> {
                if (raw < Int.MIN_VALUE || raw > Int.MAX_VALUE) {
                    throw PublicContractValidationException("Trường $key vượt phạm vi số nguyên.")
                }
                raw.toInt()
            }
            else -> throw PublicContractValidationException("Trường $key phải là số nguyên.")
        }
        if (intVal < min || intVal > max) {
            throw PublicContractValidationException("Trường $key nằm ngoài khoảng [$min, $max].")
        }
        return intVal
    }

    private fun requireNullableVndString(obj: JSONObject, key: String): String? {
        val str = requireNullableNonEmptyString(obj, key) ?: return null
        if (str.length > 16 || !VND_STRING_PATTERN.matches(str)) {
            throw PublicContractValidationException("Trường tiền tệ $key không hợp lệ.")
        }
        val big = runCatching { BigInteger(str) }.getOrNull()
            ?: throw PublicContractValidationException("Trường tiền tệ $key không hợp lệ.")
        if (big < BigInteger.ZERO || big > MAX_SAFE_VND) {
            throw PublicContractValidationException("Trường tiền tệ $key vượt giới hạn an toàn.")
        }
        return str
    }
}
