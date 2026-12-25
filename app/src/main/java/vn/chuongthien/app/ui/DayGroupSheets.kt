package vn.chuongthien.app.ui

import vn.chuongthien.app.data.Undo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.DayGroups
import vn.chuongthien.app.data.EditUndo
import vn.chuongthien.app.data.Names
import vn.chuongthien.app.data.Presets
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.tr

/**
 * Bản 1.6b (mục I, Mẫu 16.8): khi chuông cuối của một nhóm ngày có giờ khác nhau giữa từng ngày
 * (vd Thiền ngắn cuối ngày 20:26–20:32), chạm vào dòng chuông mở bảng chọn ngày để sửa riêng giờ ngày đó.
 */
@Composable
internal fun VariableLastBellSheet(
    p: Program,
    v: DayGroups.VariableLast,
    onDismiss: () -> Unit,
    onPickBell: (Long) -> Unit,
) {
    AppSheet(Names.bell(v.baseName), onDismiss) {
        Muted(
            tr("Chuông cuối mỗi ngày một giờ. Chạm một ngày để sửa giờ riêng của ngày đó.", "The last bell has a different time on each day. Tap a day to edit its time."),
            Modifier.padding(horizontal = 6.dp),
            size = 13,
        )
        SheetGroup {
            v.perDay.forEachIndexed { idx, (d, b) ->
                if (idx > 0) HorizontalDivider(color = pal.line)
                SheetRow(
                    title = p.fullDayName(d),
                    onClick = { onDismiss(); onPickBell(b.id) },
                    sub = b.shownName,
                    right = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(b.hhmm(), color = pal.title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Icon(Ico.Chev, null, tint = pal.ink3, modifier = Modifier.size(18.dp))
                        }
                    },
                )
            }
        }
    }
}

/**
 * Bản 1.6b (mục AN, Mẫu 32.5): tách một ngày ra khỏi nhóm để sửa riêng, có bảo vệ mật khẩu và Hoàn tác.
 */
@Composable
internal fun SplitDaySheet(
    p: Program,
    days: List<Int>,
    gate: Gate,
    /** Scope của màn cha: bảng đóng ngay khi bấm, dùng scope của chính bảng thì việc ghi bị hủy (lỗi A1 của 1.6b). */
    scope: CoroutineScope,
    onDismiss: () -> Unit,
    onSplitDone: (Int) -> Unit = {},
) {
    val ctx = LocalContext.current
    val undo = LocalUndo.current
    AppSheet(tr("Tách ngày nào?", "Which day?"), onDismiss) {
        SheetGroup {
            days.forEachIndexed { idx, d ->
                if (idx > 0) HorizontalDivider(color = pal.line)
                SheetRow(p.fullDayName(d), {
                    onDismiss()
                    gate.requireProgram(p, tr("Chương trình này được bảo vệ bằng mật khẩu. Nhập mật khẩu để sửa.", "This program is password protected. Enter the password to edit it.")) {
                        scope.launch(UiMain) {
                            val snap = EditUndo.programs(ctx, listOf(p.id))
                            DayGroups.splitDays(ctx, p.id, listOf(d))
                            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                            undo?.offer(UndoState.Item(tr("Đã tách %s", "Split %s").format(p.dayName(d)), undo = { EditUndo.restore(ctx, snap) }))
                            onSplitDone(d)
                        }
                    }
                })
            }
        }
        Muted(
            tr("Ngày được tách thành một dòng riêng, chuông giữ nguyên. Sau đó sửa ngày đó không đổi các ngày khác.",
                "The day becomes its own row with the same bells. Editing it then does not change the other days."),
            Modifier.padding(horizontal = 6.dp),
            size = 13,
        )
    }
}

/**
 * Bản 1.6b (mục AN, Mẫu 32.2 & 32.3): chọn nhóm/ngày khác để gộp với [myDays].
 * Chuông giống nhau thì gộp luôn (có Hoàn tác); chuông khác nhau thì hỏi "Lấy chuông theo bên nào?".
 */
@Composable
internal fun JoinDaysSheet(
    p: Program,
    bells: List<Bell>,
    myDays: List<Int>,
    gate: Gate,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
    onMerged: (List<Int>) -> Unit = {},
) {
    val ctx = LocalContext.current
    val undo = LocalUndo.current
    val groups = remember(p, bells) { DayGroups.of(p, bells) }
    val byDay = remember(bells) { bells.groupBy { it.day } }
    val myFirst = myDays.firstOrNull() ?: 0
    val myBells = byDay[myFirst].orEmpty()
    val mySet = remember(myDays) { myDays.toSet() }
    val others = remember(groups, myFirst, byDay) {
        groups.filter { it.first !in mySet }
            .map { g ->
                val gBells = byDay[g.first].orEmpty()
                val diffCount = minOf(DayGroups.diffBells(gBells, myBells).size, DayGroups.diffBells(myBells, gBells).size)
                diffCount to g
            }
            .sortedWith(compareBy<Pair<Int, DayGroups.Group>> { it.first }.thenByDescending { it.second.days.size }.thenBy { it.second.first })
    }

    var text by remember { mutableStateOf("") }
    var chooseTarget by remember { mutableStateOf<List<Int>?>(null) }

    fun proceed(picked: List<Int>) {
        val all = (myDays + picked).distinct().sorted()
        val sideList = DayGroups.sides(all, bells)
        if (sideList.size < 2) {
            onDismiss()
            gate.requireProgram(p, tr("Chương trình này được bảo vệ bằng mật khẩu. Nhập mật khẩu để sửa.", "This program is password protected. Enter the password to edit it.")) {
                scope.launch(UiMain) {
                    val snap = EditUndo.programs(ctx, listOf(p.id))
                    DayGroups.mergeDays(ctx, p.id, all, all.first())
                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                    undo?.offer(UndoState.Item(tr("Đã gộp %s", "Merged %s").format(DayGroups.title(p, all)), undo = { EditUndo.restore(ctx, snap) }))
                    onMerged(all)
                }
            }
        } else {
            chooseTarget = all
        }
    }

    val chosen = chooseTarget
    if (chosen != null) {
        ChooseSideSheet(p, bells, chosen, gate, scope, onDismiss = onDismiss, onMerged = onMerged)
        return
    }

    val parsed = remember(p, text) { if (text.isBlank()) null else DayGroups.parseSpec(p, text) }
    val typedDays = parsed?.takeIf { it.error == null }?.indices?.filter { it !in mySet }.orEmpty()
    val typedError = when {
        parsed?.error != null -> parsed.error
        parsed != null && typedDays.isEmpty() -> tr("Ngày này đang ở trong nhóm rồi.", "That day is already in this group.")
        else -> null
    }

    AppSheet(
        title = tr("Gộp %s với ngày nào?", "Merge %s with which days?").format(DayGroups.title(p, myDays)),
        onDismiss = onDismiss,
        footer = {
            PrimaryButton(tr("Tiếp tục", "Continue"), { if (typedDays.isNotEmpty()) proceed(typedDays) }, enabled = typedDays.isNotEmpty())
        },
    ) {
        if (others.isNotEmpty()) {
            SheetGroup {
                others.forEachIndexed { idx, (diffCount, g) ->
                    if (idx > 0) HorizontalDivider(color = pal.line)
                    SheetRow(
                        title = DayGroups.fullTitle(p, g.days),
                        onClick = { proceed(g.days) },
                        sub = if (diffCount == 0) tr("Chuông giống nhau, gộp luôn", "Same bells, merges right away")
                        else tr("Khác %d chuông", "%d bells differ").format(diffCount),
                        right = { Icon(Ico.Chev, null, tint = pal.ink3, modifier = Modifier.size(18.dp)) },
                    )
                }
            }
        }
        Text(tr("Hoặc gõ ngày", "Or type days"), Modifier.padding(start = 4.dp, top = 4.dp), color = pal.ink2, fontSize = 12.5.sp)
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text(tr("Ví dụ: 2, 3 hoặc 5-9", "e.g. 2, 3 or 5-9")) },
            singleLine = true,
            isError = typedError != null,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        when {
            typedError != null -> ErrorText(typedError)
            typedDays.isNotEmpty() -> Muted(
                tr("Gộp %s với %s", "Merge %s with %s").format(DayGroups.title(p, myDays), DayGroups.title(p, typedDays)),
                Modifier.padding(horizontal = 4.dp),
                size = 13,
            )
            else -> Muted(
                tr("Dấu phẩy để tách từng ngày, dấu gạch là các ngày liên tiếp.", "Use commas for separate days, dashes for ranges."),
                Modifier.padding(horizontal = 4.dp),
                size = 13,
            )
        }
    }
}

/**
 * Bản 1.6b (mục AN, Mẫu 32.3): khi gộp các ngày có chuông khác nhau, chọn lấy chuông theo bên nào (bên đông ngày hơn chọn sẵn).
 */
@Composable
internal fun ChooseSideSheet(
    p: Program,
    bells: List<Bell>,
    targetDays: List<Int>,
    gate: Gate,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
    onMerged: (List<Int>) -> Unit = {},
) {
    val ctx = LocalContext.current
    val undo = LocalUndo.current
    val byDay = remember(bells) { bells.groupBy { it.day } }
    val sideList = remember(targetDays, bells) { DayGroups.sides(targetDays, bells) }
    var selectedIdx by remember(sideList) { mutableIntStateOf(0) }
    val major = sideList.firstOrNull()?.size ?: 0 > 1

    AppSheet(
        title = tr("Lấy chuông theo bên nào?", "Which bells to keep?"),
        onDismiss = onDismiss,
        footer = {
            PrimaryButton(tr("Gộp %d ngày", "Merge %d days").format(targetDays.size), {
                val srcDay = sideList.getOrNull(selectedIdx)?.firstOrNull() ?: return@PrimaryButton
                onDismiss()
                gate.requireProgram(p, tr("Chương trình này được bảo vệ bằng mật khẩu. Nhập mật khẩu để sửa.", "This program is password protected. Enter the password to edit it.")) {
                    scope.launch(UiMain) {
                        val snap = EditUndo.programs(ctx, listOf(p.id))
                        DayGroups.mergeDays(ctx, p.id, targetDays, srcDay)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        undo?.offer(UndoState.Item(tr("Đã gộp %s", "Merged %s").format(DayGroups.title(p, targetDays)), undo = { EditUndo.restore(ctx, snap) }))
                        onMerged(targetDays)
                    }
                }
            })
        },
    ) {
        sideList.forEachIndexed { idx, side ->
            val on = selectedIdx == idx
            val title = if (idx == 0 && major) {
                tr("Theo mẫu chung, %s", "Use common schedule, %s").format(DayGroups.title(p, side))
            } else {
                tr("Theo %s", "Use %s").format(DayGroups.title(p, side))
            }
            val srcBells = byDay[side.first()].orEmpty()
            val blocks = sideList.filterIndexed { j, _ -> j != idx }.map { other ->
                val diffs = DayGroups.diffBells(byDay[other.first()].orEmpty(), srcBells)
                val maxShow = if (diffs.size > 5) 4 else 5
                val head = tr("%s đổi %d chuông", "%s changes %d bells").format(DayGroups.title(p, other), diffs.size)
                val lines = diffs.take(maxShow) + if (diffs.size > maxShow) listOf(tr("và %d chuông nữa", "and %d more").format(diffs.size - maxShow)) else emptyList()
                head to lines
            }
            val shape = RoundedCornerShape(18.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(pal.surface)
                    .border(if (on) 2.dp else 1.dp, if (on) pal.primary else pal.edge, shape)
                    .clickable(role = Role.RadioButton) { selectedIdx = idx }
                    .semantics { selected = on }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RadioButton(selected = on, onClick = null, modifier = Modifier.size(22.dp).padding(top = 2.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    blocks.forEach { (head, lines) ->
                        Text(head, color = pal.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        lines.forEach { line -> Muted(line, size = 12) }
                    }
                }
            }
        }
        Muted(
            tr("Giờ thiền ngắn cuối ngày, bài Doha và nhãn của từng ngày giữ nguyên.",
                "Short evening sitting time, daily Doha, and each day's label stay unchanged."),
            Modifier.padding(horizontal = 4.dp),
            size = 13,
        )
    }
}

/**
 * Bản 1.6b (mục AN, Mẫu 32.8): bảng "Gộp, tách ngày" trong ⋮ của mẫu khóa — chạm chip hoặc gõ ngày,
 * gộp nhiều ngày, tách nhiều ngày, hoặc "Để app tự nhóm lại".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MergeSplitSheet(
    p: Program,
    bells: List<Bell>,
    gate: Gate,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val undo = LocalUndo.current
    val groups = remember(p, bells) { DayGroups.of(p, bells) }
    val groupByDay = remember(groups) {
        buildMap { groups.forEach { g -> g.days.forEach { put(it, g) } } }
    }

    var sel by remember { mutableStateOf<List<Int>>(emptyList()) }
    var text by remember { mutableStateOf("") }
    var textError by remember { mutableStateOf<String?>(null) }
    var chooseTarget by remember { mutableStateOf<List<Int>?>(null) }

    val chosen = chooseTarget
    if (chosen != null) {
        ChooseSideSheet(p, bells, chosen, gate, scope, onDismiss = onDismiss)
        return
    }

    val alreadyOneGroup = sel.size > 1 && groupByDay[sel.first()]?.let { g -> g.days.size == sel.size && sel.all { it in g.days } } == true
    val canMerge = sel.size > 1 && !alreadyOneGroup
    val splittable = sel.filter { (groupByDay[it]?.days?.size ?: 1) > 1 }
    val isCustom = p.dayGroups != Presets.defaultDayGroups(p)

    fun toggleDay(d: Int) {
        val next = if (d in sel) sel - d else (sel + d).sorted()
        sel = next
        text = DayGroups.formatSpec(p, next)
        textError = null
    }

    AppSheet(
        title = tr("Gộp, tách ngày", "Merge or split days"),
        onDismiss = onDismiss,
        footer = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(
                    text = if (sel.size > 1) tr("Gộp %d ngày", "Merge %d days").format(sel.size) else tr("Gộp", "Merge"),
                    onClick = {
                        val sides = DayGroups.sides(sel, bells)
                        if (sides.size < 2) {
                            onDismiss()
                            gate.requireProgram(p, tr("Chương trình này được bảo vệ bằng mật khẩu. Nhập mật khẩu để sửa.", "This program is password protected. Enter the password to edit it.")) {
                                scope.launch(UiMain) {
                                    val snap = EditUndo.programs(ctx, listOf(p.id))
                                    DayGroups.mergeDays(ctx, p.id, sel, sel.first())
                                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                                    undo?.offer(UndoState.Item(tr("Đã gộp %s", "Merged %s").format(DayGroups.title(p, sel)), undo = { EditUndo.restore(ctx, snap) }))
                                }
                            }
                        } else {
                            chooseTarget = sel
                        }
                    },
                    enabled = canMerge,
                )
                OutlineButton(
                    text = if (splittable.size > 1) tr("Tách riêng %d ngày", "Split %d days").format(splittable.size) else tr("Tách riêng", "Split"),
                    onClick = {
                        val cut = splittable
                        onDismiss()
                        gate.requireProgram(p, tr("Chương trình này được bảo vệ bằng mật khẩu. Nhập mật khẩu để sửa.", "This program is password protected. Enter the password to edit it.")) {
                            scope.launch(UiMain) {
                                val snap = EditUndo.programs(ctx, listOf(p.id))
                                DayGroups.splitDays(ctx, p.id, cut)
                                Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                                undo?.offer(UndoState.Item(tr("Đã tách %s", "Split %s").format(DayGroups.title(p, cut)), undo = { EditUndo.restore(ctx, snap) }))
                            }
                        }
                    },
                    enabled = splittable.isNotEmpty(),
                )
            }
        },
    ) {
        Muted(tr("Chạm các ngày muốn gộp hoặc tách.", "Tap the days to merge or split."), Modifier.padding(horizontal = 4.dp), size = 13)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            for (d in 0 until p.dayCount) {
                val on = d in sel
                val shape = RoundedCornerShape(14.dp)
                val label = if (p.numbered) "${p.num(d)}" else p.dayName(d)
                Box(
                    Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                        .clip(shape)
                        .background(if (on) pal.primary else pal.surface2)
                        .clickable(role = Role.Button) { toggleDay(d) }
                        .semantics { selected = on }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, color = if (on) pal.onPrimary else pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(tr("Hoặc gõ ngày", "Or type days"), Modifier.padding(start = 4.dp, top = 4.dp), color = pal.ink2, fontSize = 12.5.sp)
        OutlinedTextField(
            value = text,
            onValueChange = { v ->
                text = v
                if (v.isBlank()) {
                    sel = emptyList(); textError = null
                } else {
                    val r = DayGroups.parseSpec(p, v)
                    if (r.error != null) { sel = emptyList(); textError = r.error }
                    else { sel = r.indices; textError = null }
                }
            },
            placeholder = { Text(tr("Ví dụ: 1, 2, 3 hoặc 6-9", "e.g. 1, 2, 3 or 6-9")) },
            singleLine = true,
            isError = textError != null,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        when {
            textError != null -> ErrorText(textError!!)
            sel.isEmpty() -> Muted(
                tr("Dấu phẩy để tách từng ngày, dấu gạch là các ngày liên tiếp.", "Use commas for separate days, dashes for ranges."),
                Modifier.padding(horizontal = 4.dp),
                size = 13,
            )
            else -> Muted(
                tr("Đang chọn %s", "Selected %s").format(DayGroups.title(p, sel)) +
                    if (alreadyOneGroup) tr(", đã là một nhóm", ", already one group") else "",
                Modifier.padding(horizontal = 4.dp),
                size = 13,
            )
        }
        if (isCustom) {
            SheetGroup {
                SheetRow(
                    title = tr("Để app tự nhóm lại", "Let the app group automatically"),
                    icon = Ico.Hist,
                    onClick = {
                        onDismiss()
                        gate.requireProgram(p, tr("Chương trình này được bảo vệ bằng mật khẩu. Nhập mật khẩu để sửa.", "This program is password protected. Enter the password to edit it.")) {
                            scope.launch(UiMain) {
                                val snap = EditUndo.programs(ctx, listOf(p.id))
                                DayGroups.resetAuto(ctx, p.id)
                                Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                                undo?.offer(UndoState.Item(tr("App đã tự nhóm lại", "Grouped automatically"), undo = { EditUndo.restore(ctx, snap) }))
                            }
                        }
                    },
                )
            }
        }
    }
}

/** Việc trong ⋮ của một chương trình cần bảng riêng; mở được từ danh sách mẫu lẫn trong màn của mẫu (A6). */
internal enum class ProgramTool { DAYS, GROUPS, LAST_DAY }

@Composable
internal fun ProgramToolSheet(tool: ProgramTool, p: Program, bells: List<Bell>, gate: Gate, scope: CoroutineScope, onDismiss: () -> Unit, onChanged: () -> Unit = {}) {
    val ctx = LocalContext.current
    val undo = LocalUndo.current
    val reason = programReason(p)
    when (tool) {
        ProgramTool.GROUPS -> MergeSplitSheet(p, bells, gate, scope, onDismiss = onDismiss)
        ProgramTool.LAST_DAY -> LastDaySheet(p, bells.filter { it.day == p.dayCount - 1 }, onDismiss = onDismiss) { min ->
            onDismiss()
            gate.requireProgram(p, reason) {
                scope.launch(UiMain) {
                    val snap = Undo.snapProgram(ctx, p)
                    ProgramOps.setLastDayCut(ctx, p.id, min)
                    undo?.offer(UndoState.Item(tr("Đã đổi ngày cuối", "Last day changed"), undo = { Undo.restoreProgramState(ctx, snap) }))
                    onChanged()
                }
            }
        }
        ProgramTool.DAYS -> {
            var drop by remember { mutableStateOf(false) }
            if (!drop) AppSheet(tr("Thêm, bớt ngày", "Add or remove days"), onDismiss) {
                Stepper(tr("%d ngày", "%d days").format(p.dayCount), { d ->
                    if (d > 0) gate.requireProgram(p, reason) { scope.launch(UiMain) { ProgramOps.insertDay(ctx, p, Int.MAX_VALUE); onChanged() } }
                    else if (p.dayCount > 1) drop = true
                }, tr("Bớt ngày cuối", "Remove the last day"), tr("Thêm ngày", "Add day"),
                    sub = if (p.numbered) tr("%s đến %s", "%s to %s").format(p.dayName(0), p.dayName(p.dayCount - 1)) else null, prev = "−1", next = "+1")
                Muted(tr("Thêm hoặc bớt ở cuối. Muốn chèn vào giữa: bấm ⋮ của từng ngày.", "Adds or removes at the end. To insert in between, tap ⋮ on a day."), size = 13)
            } else AppDialog(tr("Bớt %s?", "Remove %s?").format(p.dayName(p.dayCount - 1)), onDismiss, confirm = tr("Bớt ngày", "Remove day"), danger = true, onConfirm = {
                onDismiss()
                gate.requireProgram(p, reason) {
                    scope.launch(UiMain) {
                        val snap = Undo.snapProgram(ctx, p)
                        val name = p.dayName(p.dayCount - 1)
                        ProgramOps.deleteDay(ctx, p, p.dayCount - 1)
                        undo?.offer(UndoState.Item(tr("Đã xóa %s", "%s deleted").format(name), undo = { Undo.restoreProgramState(ctx, snap) }))
                        onChanged()
                    }
                }
            }) { Muted(tr("Các chuông của ngày này cũng bị xóa. Bấm Hoàn tác ngay sau đó để lấy lại.", "Its bells are deleted too. Tap Undo right after to get them back.")) }
        }
    }
}
