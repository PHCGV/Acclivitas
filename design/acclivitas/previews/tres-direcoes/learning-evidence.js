// Local pedagogical evidence only. No grading, rewards, networking or UI effects.
// createStore({ storage: {read(key), write(key, json)}, key?, now? }): synchronous port.
// Each command returns {value, replayed, persistence}; validation/conflicts throw .code.
// Authorize exposure BEFORE revealing; confirmExposure records actual presentation.
// snapshot() is a full LOCAL backup (may contain drafts); exportReport() omits their text.
(function (root) {
  'use strict';
  const SCHEMA_VERSION = 1;
  const DEFAULT_KEY = 'acclivitas.preview.learningEvidence.v1';
  const CONTEXT = ['profile', 'courseId', 'language', 'level', 'courseVersion', 'contentHash', 'policyVersion'];
  const FORMATS = ['CHOICE', 'COPY', 'GAP', 'SHORT', 'OPEN', 'ORAL'];
  const MODALITIES = ['READING', 'WRITING', 'LISTENING', 'SPEAKING'];
  const REASONS = Object.freeze(['REQUEST_UNCLEAR', 'WORD', 'RULE', 'MEMORY', 'WRITING', 'INTERFACE', 'PAUSE', 'OTHER']);
  function fail(code, message) { const error = new Error(message || code); error.code = code; throw error; }
  function check(condition, code) { if (!condition) fail(code); }
  function text(value, field, max = 200) {
    check(typeof value === 'string' && value.trim().length > 0 && value.length <= max, 'INVALID_' + field);
    return value;
  }
  function oneOf(value, values, field) { check(values.includes(value), 'INVALID_' + field); return value; }
  function copy(value) { return JSON.parse(JSON.stringify(value)); }
  function canonical(value) {
    if (Array.isArray(value)) return '[' + value.map(canonical).join(',') + ']';
    if (value && typeof value === 'object') return '{' + Object.keys(value).sort().map(k => JSON.stringify(k) + ':' + canonical(value[k])).join(',') + '}';
    return JSON.stringify(value);
  }
  function context(input) {
    check(input && typeof input === 'object', 'INVALID_CONTEXT');
    return Object.fromEntries(CONTEXT.map(k => [k, text(input[k], k)]));
  }
  function identity(input) {
    const result = context(input);
    for (const k of ['opportunityId', 'attemptId', 'itemId', 'familyId']) result[k] = text(input[k], k);
    check(Array.isArray(input.objectiveIds) && input.objectiveIds.length > 0, 'INVALID_OBJECTIVES');
    result.objectiveIds = [...new Set(input.objectiveIds.map(v => text(v, 'OBJECTIVE')))].sort();
    result.format = oneOf(input.format, FORMATS, 'FORMAT');
    result.plannedModality = oneOf(input.plannedModality, MODALITIES, 'MODALITY');
    result.effectiveModality = oneOf(input.effectiveModality, MODALITIES, 'MODALITY');
    result.mode = oneOf(input.mode, ['GUIDED', 'APPLICATION', 'REVIEW', 'RESERVED'], 'MODE');
    check(input.historyKnown === undefined || typeof input.historyKnown === 'boolean', 'INVALID_HISTORY');
    result.historyKnown = input.historyKnown === true;
    // Optional to preserve replay signatures and identities of existing v1 events.
    check(input.mayClaimNewIndependent === undefined || typeof input.mayClaimNewIndependent === 'boolean', 'INVALID_NEW_EVIDENCE_POLICY');
    if (input.mayClaimNewIndependent !== undefined) result.mayClaimNewIndependent = input.mayClaimNewIndependent;
    return result;
  }
  function keyFor(id) { return JSON.stringify([...CONTEXT.map(k => id[k]), id.opportunityId]); }
  function draftFor(id, value) {
    check(value && typeof value === 'object', 'INVALID_RESPONSE');
    if (id.format === 'CHOICE') {
      check(Object.keys(value).every(k => ['choiceIndex', 'choiceId'].includes(k)), 'INVALID_RESPONSE');
      check(Number.isInteger(value.choiceIndex) && value.choiceIndex >= 0, 'INVALID_CHOICE');
      return { choiceIndex: value.choiceIndex, ...(value.choiceId === undefined ? {} : {choiceId: text(value.choiceId, 'CHOICE_ID')}) };
    }
    check(Object.keys(value).every(k => ['text', 'selectionStart', 'selectionEnd', 'selectionDirection'].includes(k)), 'INVALID_RESPONSE');
    check(typeof value.text === 'string' && value.text.length <= 10000, 'INVALID_TEXT');
    const start = value.selectionStart ?? value.text.length, end = value.selectionEnd ?? start;
    check(Number.isInteger(start) && Number.isInteger(end) && start >= 0 && end >= start && end <= value.text.length, 'INVALID_SELECTION');
    if(value.selectionDirection!==undefined)oneOf(value.selectionDirection,['forward','backward','none'],'SELECTION_DIRECTION');
    return { text: value.text, selectionStart: start, selectionEnd: end,
      ...(value.selectionDirection===undefined?{}:{selectionDirection:value.selectionDirection}) };
  }
  function browserStorage() {
    return { read: key => root.localStorage.getItem(key), write: (key, value) => root.localStorage.setItem(key, value) };
  }
  function exposureFor(input) {
    check(input && typeof input === 'object', 'INVALID_EXPOSURE');
    const e = { context: context(input.context), familyId: text(input.familyId, 'FAMILY'),
      contentId: text(input.contentId, 'CONTENT'), opportunityKey: input.opportunityKey ?? null,
      intent: oneOf(input.intent, ['TEACHING', 'EXAMPLE', 'FEEDBACK', 'SUPPORT', 'SOLUTION', 'STIMULUS'], 'INTENT'),
      effect: oneOf(input.effect, ['NONE', 'FAMILY_SPECIFIC', 'SOLUTION'], 'EFFECT'), level: input.level ?? 0 };
    check(Number.isInteger(e.level) && e.level >= 0 && e.level <= 4, 'INVALID_HELP_LEVEL');
    check(e.opportunityKey === null || typeof e.opportunityKey === 'string', 'INVALID_OPPORTUNITY');
    check(e.intent !== 'STIMULUS' || (e.effect === 'NONE' && e.level === 0), 'INVALID_STIMULUS');
    check(e.effect !== 'NONE' || e.level === 0, 'INVALID_HELP_LEVEL');
    check(e.intent !== 'SUPPORT' || (e.opportunityKey !== null && e.level > 0 && e.effect !== 'NONE'), 'INVALID_SUPPORT');
    check(e.intent !== 'SOLUTION' || e.effect === 'SOLUTION', 'INVALID_SOLUTION');
    check(e.level !== 4 || e.effect === 'SOLUTION', 'INVALID_SOLUTION');
    return e;
  }
  function submissionFor(id, input) {
    check(input && input.evaluation, 'INVALID_EVALUATION');
    const response = draftFor(id, input.response), e = input.evaluation;
    if ('text' in response) check(response.text.trim().length > 0, 'EMPTY_RESPONSE');
    const origin = oneOf(e.origin, ['RULE', 'HUMAN', 'SELF', 'UNASSESSED'], 'EVALUATION_ORIGIN');
    const decision = oneOf(e.decision, ['CORRECT', 'EQUIVALENT', 'INCORRECT', 'NOT_ASSESSED'], 'DECISION');
    check((origin === 'UNASSESSED') === (decision === 'NOT_ASSESSED'), 'INVALID_EVALUATION');
    check(Array.isArray(e.objectiveIds) && e.objectiveIds.every(v => id.objectiveIds.includes(v)), 'INVALID_EVALUATED_OBJECTIVES');
    const objectiveIds = [...new Set(e.objectiveIds)].sort();
    check(origin === 'UNASSESSED' || objectiveIds.length > 0, 'INVALID_EVALUATED_OBJECTIVES');
    return { response, evaluation: { origin, decision, objectiveIds } };
  }
  function createStore(options = {}) {
    const io = options.storage === undefined ? browserStorage() : options.storage;
    const key = options.key === undefined ? DEFAULT_KEY : text(options.key, 'STORAGE_KEY');
    const now = options.now || Date.now;
    let document = { schemaVersion: SCHEMA_VERSION, events: [] };
    let model = { opportunities: new Map(), commands: new Map(), exposures: new Map() };
    let baseRaw = null, blocked = null, saved = false, reason = 'NO_STORAGE';
    let persistedIds = new Set();

    function owned(m, opportunityKey) {
      check(typeof opportunityKey === 'string' && m.opportunities.has(opportunityKey), 'OPPORTUNITY_NOT_FOUND');
      return m.opportunities.get(opportunityKey);
    }
    function sameContext(a, b) { return CONTEXT.every(k => a[k] === b[k]); }
    function maxHelp(m, o, timing, presentedOnly = false) {
      let maximum = !presentedOnly && timing === 'BEFORE' && o.identity.mode === 'GUIDED' ? 1 : 0;
      for (const e of m.exposures.values()) if (e.opportunityKey === o.key &&
        (presentedOnly ? e.presented && e.presentedTiming === timing : e.timing === timing)) {
        maximum = Math.max(maximum, e.effect === 'SOLUTION' ? 4 : e.effect === 'FAMILY_SPECIFIC' ? Math.max(1, e.level) : e.level);
      }
      return maximum;
    }
    function novelty(m, o) {
      const seenExposure = [...m.exposures.values()].some(e => sameContext(e.context, o.identity) &&
        e.familyId === o.identity.familyId && e.effect !== 'NONE');
      const seenTask = [...m.opportunities.values()].some(other => other.key !== o.key &&
        sameContext(other.identity, o.identity) && other.identity.familyId === o.identity.familyId && other.presented);
      if (seenExposure || seenTask) return 'SEEN';
      return o.identity.historyKnown && !blocked ? 'NEW' : 'UNKNOWN';
    }
    function view(m, opportunityKey) {
      const o = owned(m, opportunityKey);
      return copy({ ...o, maxHelpBefore: maxHelp(m, o, 'BEFORE'), maxHelpAfter: maxHelp(m, o, 'AFTER'),
        maxHelpPresentedBefore: maxHelp(m, o, 'BEFORE', true), maxHelpPresentedAfter: maxHelp(m, o, 'AFTER', true),
        draftPersistence: { revision: o.draftRevision, saved: o.draftRevision !== null && !blocked && persistedIds.has(o.draftRevision) },
        novelty: o.initial ? o.initial.novelty : novelty(m, o) });
    }
    function apply(m, event) {
      const d = event.data;
      switch (event.type) {
        case 'OFFER': {
          const id = identity(d.identity), opportunityKey = keyFor(id), existing = m.opportunities.get(opportunityKey);
          check(!existing || canonical(existing.identity) === canonical(id), 'IDENTITY_CONFLICT');
          if (!existing) {
            check(![...m.opportunities.values()].some(o => CONTEXT.every(k => o.identity[k] === id[k]) && o.identity.attemptId === id.attemptId), 'ATTEMPT_CONFLICT');
            m.opportunities.set(opportunityKey, { key: opportunityKey, identity: id, presented: false,
              omitted: false, interrupted: false, unavailable: false, blocked: false, active: false,
              draft: null, draftRevision: null, initial: null, rescues: [], reasons: [] });
          }
          return view(m, opportunityKey);
        }
        case 'TRANSITION': {
          const o = owned(m, d.key);
          oneOf(d.phase, ['PRESENTED', 'OMITTED', 'INTERRUPTED', 'UNAVAILABLE'], 'PHASE');
          check(o.initial === null && !o.omitted, 'FINALIZED');
          check(d.code === null || /^[A-Z0-9_]{1,80}$/.test(d.code), 'INVALID_TECHNICAL_CODE');
          if (d.phase === 'PRESENTED') { o.presented = true; o.blocked = false; o.active = true; }
          if (d.phase === 'OMITTED') { check(!o.blocked, 'TECHNICALLY_UNAVAILABLE'); o.omitted = true; o.active = false; }
          if (d.phase === 'INTERRUPTED') { o.interrupted = true; o.active = false; }
          if (d.phase === 'UNAVAILABLE') { o.unavailable = true; o.blocked = true; o.active = false; }
          return view(m, d.key);
        }
        case 'DRAFT': {
          const o = owned(m, d.key);
          check(o.initial === null && !o.omitted, 'FINALIZED');
          o.draft = draftFor(o.identity, d.draft);
          o.draftRevision = event.id;
          return view(m, d.key);
        }
        case 'EXPOSURE': {
          const e = exposureFor(d), o = e.opportunityKey === null ? null : owned(m, e.opportunityKey);
          check(!o || sameContext(e.context, o.identity), 'CONTEXT_MISMATCH');
          const specific = e.effect !== 'NONE' || e.level > 0;
          check(!specific || !o || o.identity.mode !== 'RESERVED' || o.initial !== null, 'HELP_FORBIDDEN');
          check(!specific || ![...m.opportunities.values()].some(p => p.active && p.identity.mode === 'RESERVED' &&
            p.initial === null && sameContext(p.identity, e.context) && p.identity.familyId === e.familyId), 'HELP_FORBIDDEN');
          const result = { ...e, id: event.id, presented: false, presentedTiming: null, presentedAt: null, at: event.at,
            timing: o ? (o.initial === null ? 'BEFORE' : 'AFTER') : 'OUTSIDE' };
          m.exposures.set(event.id, result);
          return copy(result);
        }
        case 'EXPOSURE_PRESENTED': {
          const e = m.exposures.get(d.exposureId);
          check(e, 'EXPOSURE_NOT_FOUND');
          // The earlier authorization remains the conservative assistance boundary.
          if (!e.presented) {
            const o = e.opportunityKey === null ? null : owned(m, e.opportunityKey);
            e.presented = true; e.presentedAt = event.at;
            e.presentedTiming = o ? (o.initial === null ? 'BEFORE' : 'AFTER') : 'OUTSIDE';
          }
          return copy(e);
        }
        case 'SUBMIT': {
          const o = owned(m, d.key);
          check(o.initial === null && !o.omitted, 'FINALIZED');
          check(!o.blocked, 'TECHNICALLY_UNAVAILABLE'); check(o.presented, 'NOT_PRESENTED');
          const submission = submissionFor(o.identity, d.submission), before = maxHelp(m, o, 'BEFORE');
          o.initial = { ...submission, at: event.at, maxHelpBefore: before, assisted: before > 0,
            novelty: novelty(m, o) };
          o.active = false;
          return view(m, d.key);
        }
        case 'RESCUE': {
          const o = owned(m, d.key); check(o.initial !== null, 'INITIAL_REQUIRED');
          const submission = submissionFor(o.identity, d.submission);
          o.rescues.push({ ...submission, at: event.at, maxHelp: Math.max(maxHelp(m, o, 'BEFORE'), maxHelp(m, o, 'AFTER')) });
          return view(m, d.key);
        }
        case 'REASON': {
          const o = owned(m, d.key);
          check(d.reason === null || REASONS.includes(d.reason), 'INVALID_REASON');
          o.reasons.push({ reason: d.reason, at: event.at });
          return { key: d.key, reason: d.reason };
        }
        default: fail('UNKNOWN_EVENT');
      }
    }
    function replay(doc) {
      check(doc && doc.schemaVersion === SCHEMA_VERSION && Array.isArray(doc.events), 'INVALID_DOCUMENT');
      const m = { opportunities: new Map(), commands: new Map(), exposures: new Map() };
      for (const event of doc.events) {
        text(event.id, 'COMMAND_ID'); text(event.type, 'EVENT_TYPE');
        check(Number.isFinite(event.at) && event.at >= 0 && event.data && typeof event.data === 'object', 'INVALID_EVENT');
        check(!m.commands.has(event.id), 'DUPLICATE_EVENT');
        const result = apply(m, event);
        m.commands.set(event.id, { signature: canonical({ type: event.type, data: event.data }), result });
      }
      return m;
    }
    if (io) {
      try {
        baseRaw = io.read(key);
        check(baseRaw === null || typeof baseRaw === 'string', 'INVALID_STORAGE_VALUE');
        if (baseRaw !== null) {
          const loaded = JSON.parse(baseRaw);
          if (loaded && loaded.schemaVersion !== undefined && loaded.schemaVersion !== SCHEMA_VERSION) fail('UNSUPPORTED_SCHEMA');
          const restored = replay(loaded);
          document = loaded; model = restored;
          persistedIds = new Set(document.events.map(e => e.id));
        }
        saved = true; reason = null;
      } catch (e) {
        blocked = e.code === 'UNSUPPORTED_SCHEMA' ? 'UNSUPPORTED_SCHEMA' :
          baseRaw === null ? 'READ_FAILED' : 'CORRUPT_STORAGE';
        reason = blocked;
      }
    }
    function persistence() { return { saved, mode: saved ? 'LOCAL' : 'MEMORY', reason }; }
    function checkStorage() {
      if (!io || blocked) return;
      try {
        // An uncertain earlier history cannot support a claim of novelty.
        if (io.read(key) !== baseRaw) blocked = 'STORAGE_CHANGED';
      } catch (_) { blocked = 'READ_FAILED'; }
      if (blocked) { saved = false; reason = blocked; }
    }
    function flush() {
      checkStorage();
      if (!io || blocked) { saved = false; reason = blocked || 'NO_STORAGE'; return persistence(); }
      try {
        // This check is conservative detection, not a cross-tab lock or merge.
        const raw = JSON.stringify(document);
        io.write(key, raw);
        check(io.read(key) === raw, 'WRITE_NOT_RETAINED');
        baseRaw = raw; saved = true; reason = null;
        persistedIds = new Set(document.events.map(e => e.id));
      } catch (_) { saved = false; reason = 'WRITE_FAILED'; }
      return persistence();
    }
    function execute(type, commandId, data) {
      text(commandId, 'COMMAND_ID');
      const clean = copy(data), signature = canonical({ type, data: clean }), prior = model.commands.get(commandId);
      if (prior) {
        check(prior.signature === signature, 'COMMAND_CONFLICT');
        if (!saved) flush();
        return { value: commandValue(type, prior.result), replayed: true, persistence: persistence() };
      }
      const at = now(); check(Number.isFinite(at) && at >= 0, 'INVALID_TIME');
      const event = { id: commandId, type, data: clean, at };
      checkStorage();
      const value = apply(model, event);
      document.events.push(event);
      model.commands.set(commandId, { signature, result: copy(value) });
      flush();
      return { value: commandValue(type, value), replayed: false, persistence: persistence() };
    }
    function commandValue(type, result) {
      if (['OFFER', 'TRANSITION', 'DRAFT', 'SUBMIT', 'RESCUE'].includes(type)) return view(model, result.key);
      if (type === 'EXPOSURE') return copy(model.exposures.get(result.id));
      return copy(result);
    }
    function pendingExposure(input) {
      const expected = exposureFor(input), fields = ['opportunityKey', 'familyId', 'contentId', 'intent', 'effect', 'level'];
      const latest = [...model.exposures.values()].findLast(e => sameContext(e.context, expected.context) &&
        fields.every(field => e[field] === expected[field]));
      return latest && !latest.presented ? { id: latest.id } : null;
    }
    const FILTERS = [...CONTEXT, 'format', 'plannedModality', 'effectiveModality', 'mode', 'objectiveId'];
    const matches = (o, filter) => Object.entries(filter).every(([k, v]) =>
      k === 'objectiveId' ? o.identity.objectiveIds.includes(v) : o.identity[k] === v);
    function selected(filter) {
      check(filter && typeof filter === 'object' && Object.keys(filter).every(k => FILTERS.includes(k)), 'INVALID_FILTER');
      return [...model.opportunities.values()].filter(o => matches(o, filter));
    }
    function report(filter = {}, includeGroups = true) {
      return summarize(selected(filter), filter, includeGroups);
    }
    function summarize(all, filter, includeGroups) {
      const initial = all.filter(o => o.initial !== null), positive = o => ['CORRECT', 'EQUIVALENT'].includes(o.initial.evaluation.decision);
      const judged = o => filter.objectiveId ? o.initial.evaluation.objectiveIds.includes(filter.objectiveId) : o.initial.evaluation.objectiveIds.length > 0;
      const verified = o => judged(o) && ['RULE', 'HUMAN'].includes(o.initial.evaluation.origin);
      const measuresModality = o => o.identity.format !== 'COPY' &&
        (o.identity.effectiveModality !== 'WRITING' || ['SHORT', 'OPEN'].includes(o.identity.format));
      const independent = o => positive(o) && verified(o) && measuresModality(o) && !o.initial.assisted;
      const technicalExcluded = all.filter(o => o.blocked && o.initial === null && !o.omitted).length;
      const result = { offered: all.length, presented: all.filter(o => o.presented).length,
        omitted: all.filter(o => o.omitted).length, interrupted: all.filter(o => o.interrupted).length,
        unavailable: all.filter(o => o.unavailable).length, technicalExcluded,
        denominator: all.length - technicalExcluded, responded: initial.length,
        pending: all.filter(o => o.initial === null && !o.omitted && !o.blocked).length,
        assisted: initial.filter(o => o.initial.assisted).length,
        incorrect: initial.filter(o => verified(o) && o.initial.evaluation.decision === 'INCORRECT').length,
        selfAssessed: initial.filter(o => o.initial.evaluation.origin === 'SELF').length,
        unassessed: initial.filter(o => o.initial.evaluation.origin === 'UNASSESSED' || !judged(o) || !measuresModality(o)).length,
        independentNewCorrect: initial.filter(o => o.identity.mayClaimNewIndependent !== false && independent(o) && o.initial.novelty === 'NEW' &&
          ['APPLICATION', 'RESERVED'].includes(o.identity.mode) &&
          (filter.objectiveId || o.identity.objectiveIds.every(id => o.initial.evaluation.objectiveIds.includes(id)))).length,
        unknownNovelty: initial.filter(o => o.initial.novelty === 'UNKNOWN').length,
        verifiedWriting: initial.filter(o => independent(o) && ['SHORT', 'OPEN'].includes(o.identity.format) && o.identity.effectiveModality === 'WRITING').length,
        rescued: all.filter(o => o.rescues.length > 0).length };
      if (includeGroups) {
        const groups = new Map();
        for (const o of all) for (const objectiveId of o.identity.objectiveIds) {
          if (filter.objectiveId && objectiveId !== filter.objectiveId) continue;
          const scope = { ...context(o.identity), format: o.identity.format, plannedModality: o.identity.plannedModality,
            effectiveModality: o.identity.effectiveModality, mode: o.identity.mode, objectiveId };
          groups.set(canonical(scope), scope);
        }
        result.groups = [...groups.values()].map(scope => ({
          identity: scope, counts: summarize(all.filter(o => matches(o, scope)), scope, false)
        }));
      }
      return result;
    }
    function exportReport(filter = {}, {opportunityKeys} = {}) {
      check(opportunityKeys === undefined || Array.isArray(opportunityKeys), 'INVALID_EXPORT_SELECTION');
      const keys = opportunityKeys === undefined ? null : new Set(opportunityKeys);
      const all = selected(filter).filter(o => !keys || keys.has(o.key));
      const profiles = new Map();
      function publicContext(id) {
        if (!profiles.has(id.profile)) profiles.set(id.profile, 'profile-' + (profiles.size + 1));
        return { ...context(id), profile: profiles.get(id.profile) };
      }
      const totals = summarize(all, filter, true);
      totals.groups = totals.groups.map(g => ({ ...g, identity: { ...g.identity, ...publicContext(g.identity) } }));
      const opportunities = all.map((o, index) => {
        const { opportunityId, attemptId, ...id } = o.identity;
        return { reference: 'opportunity-' + (index + 1), identity: { ...id, ...publicContext(id) },
          presented: o.presented, omitted: o.omitted, interrupted: o.interrupted, unavailable: o.unavailable,
          maxHelpBefore: maxHelp(model, o, 'BEFORE'), maxHelpAfter: maxHelp(model, o, 'AFTER'),
          maxHelpPresentedBefore: maxHelp(model, o, 'BEFORE', true), maxHelpPresentedAfter: maxHelp(model, o, 'AFTER', true),
          initial: o.initial ? { evaluation: copy(o.initial.evaluation), assisted: o.initial.assisted, novelty: o.initial.novelty } : null,
          rescues: o.rescues.length, reasons: o.reasons.map(r => r.reason) };
      });
      return { schemaVersion: SCHEMA_VERSION, kind: 'LOCAL_LEARNING_EVIDENCE_REPORT',
        persistence: persistence(), totals, opportunities };
    }
    return Object.freeze({
      offer: (id, input) => execute('OFFER', id, { identity: identity(input) }),
      transition: (id, opportunityKey, phase, details = {}) => execute('TRANSITION', id, { key: opportunityKey, phase, code: details.code ?? null }),
      saveDraft: (id, opportunityKey, draft) => execute('DRAFT', id, { key: opportunityKey, draft: draftFor(owned(model, opportunityKey).identity, draft) }),
      authorizeExposure: (id, input) => execute('EXPOSURE', id, exposureFor(input)),
      pendingExposure,
      confirmExposure: (id, exposureId) => execute('EXPOSURE_PRESENTED', id, { exposureId: text(exposureId, 'EXPOSURE_ID') }),
      submit: (id, opportunityKey, input) => execute('SUBMIT', id, { key: opportunityKey, submission: submissionFor(owned(model, opportunityKey).identity, input) }),
      rescue: (id, opportunityKey, input) => execute('RESCUE', id, { key: opportunityKey, submission: submissionFor(owned(model, opportunityKey).identity, input) }),
      reportReason: (id, opportunityKey, reason = null) => execute('REASON', id, { key: opportunityKey, reason }),
      get: opportunityKey => view(model, opportunityKey), report, exportReport, persistence, flush,
      list: (filter = {}) => selected(filter).map(o => view(model, o.key)),
      snapshot: () => copy(document),
    });
  }
  const api = Object.freeze({ SCHEMA_VERSION, DEFAULT_KEY, REASONS, createStore, browserStorage });
  root.AcclivitasLearningEvidence = api;
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
})(typeof window === 'undefined' ? globalThis : window);
