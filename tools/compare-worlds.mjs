import fs from "node:fs"
import path from "node:path"
import zlib from "node:zlib"

const usage = `usage: node tools/compare-worlds.mjs <worldA> <worldB> [<x1> <y1> <z1> <x2> <y2> <z2>] [dimension] [options]
  with a block box: every chunk of the box must be fully generated in both worlds (dimension defaults to overworld)
  without a box: every chunk that is fully generated in both worlds is compared, in every dimension
  --chunks <x1>,<z1>,<x2>,<z2>   only compare this chunk range
  --skip-chunks <x1>,<z1>,<x2>,<z2>  leave this chunk range out (not with a block box)
  --areas <file>[,<file>]        only compare the chunks of these areas, which must be fully generated, and count differences per area
                                 (one area per line: <dimension> <x1> <z1> <x2> <z2> [label], in chunks)
  --dimension <name>[,<name>]    overworld, the_nether, the_end
  --ignore-blocks <id>[,<id>]    leave out positions holding one of these blocks in either world, with their block entities
  --starts                       also compare the structure starts stored in each chunk
  --entities                     also compare entities (type, position and data without UUIDs)
  --ignore-entity-fields <a>,<b> entity data fields to leave out at any depth, for values the game rolls unseeded
  --block-ticks                  also compare scheduled block ticks
  --fluid-ticks                  also compare scheduled fluid ticks
  --post-processing              also compare pending post processing positions
  --all                          all of the above`

const flags = new Set(["entities", "block-ticks", "fluid-ticks", "post-processing", "starts", "all"])
const valued = new Set(["chunks", "skip-chunks", "areas", "dimension", "ignore-blocks", "ignore-entity-fields"])
const positional = []
const options = {}
const args = process.argv.slice(2)
for (let i = 0; i < args.length; i++) {
  const arg = args[i]
  const name = arg.slice(2)
  if (!arg.startsWith("--")) positional.push(arg)
  else if (flags.has(name)) options[name] = true
  else if (valued.has(name) && args[i + 1] !== undefined) options[name] = args[++i]
  else fail(`unknown option ${arg}`)
}
const [worldA, worldB, ...rest] = positional
if (!worldA || !worldB || ![0, 1, 6, 7].includes(rest.length)) fail()
const strict = rest.length >= 6
const box = strict ? rest.slice(0, 6).map(Number) : [-Infinity, -Infinity, -Infinity, Infinity, Infinity, Infinity]
if (box.some(Number.isNaN)) fail()
const [x1, y1, z1, x2, y2, z2] = box
const chunkRange = options.chunks ? options.chunks.split(",").map(Number) : strict ? [x1 >> 4, z1 >> 4, x2 >> 4, z2 >> 4] : [-Infinity, -Infinity, Infinity, Infinity]
if (chunkRange.length !== 4 || chunkRange.some(Number.isNaN)) fail()
const [cx1, cz1, cx2, cz2] = chunkRange
const skipRange = options["skip-chunks"] ? options["skip-chunks"].split(",").map(Number) : [Infinity, Infinity, -Infinity, -Infinity]
if (skipRange.length !== 4 || skipRange.some(Number.isNaN) || (strict && options["skip-chunks"])) fail()
const [sx1, sz1, sx2, sz2] = skipRange
if (strict && options.areas) fail()
const areas = options.areas ? options.areas.split(",").flatMap(readAreas) : null
const dimensionArg = options.dimension ?? rest[strict ? 6 : 0]
const dimensions = dimensionArg ? dimensionArg.split(",") : strict ? ["overworld"] : areas ? Array.from(new Set(areas.map(area => area.dimension))) : ["overworld", "the_nether", "the_end"]
const ignoredBlocks = new Set(options["ignore-blocks"]?.split(","))
const ignoredEntityFields = new Set(["UUID"].concat((options["ignore-entity-fields"] ?? "").split(",")))
const checks = {
  starts: options.all || options.starts,
  entities: options.all || options.entities,
  blockTicks: options.all || options["block-ticks"],
  fluidTicks: options.all || options["fluid-ticks"],
  postProcessing: options.all || options["post-processing"]
}

function fail(message) {
  if (message) console.error(message)
  console.error(usage)
  process.exit(2)
}

function readAreas(file) {
  return fs.readFileSync(file, "utf8").split(/\r?\n/).filter(line => line.trim() && !line.startsWith("#")).map(line => {
    const [dimension, ...parts] = line.trim().split(/\s+/)
    const rect = parts.slice(0, 4).map(Number)
    if (rect.length !== 4 || rect.some(Number.isNaN)) fail(`bad area in ${file}: ${line}`)
    return { dimension: dimension.replace(/^minecraft:/, ""), rect, label: parts.slice(4).join(" ") || rect.join(",") }
  })
}

function parseNbt(buf) {
  let o = 0
  function readString() {
    const len = buf.readUInt16BE(o)
    o += 2
    const s = buf.toString("utf8", o, o + len)
    o += len
    return s
  }
  function readPayload(type) {
    switch (type) {
      case 1: return buf.readInt8(o++)
      case 2: o += 2; return buf.readInt16BE(o - 2)
      case 3: o += 4; return buf.readInt32BE(o - 4)
      case 4: o += 8; return buf.readBigInt64BE(o - 8)
      case 5: o += 4; return buf.readFloatBE(o - 4)
      case 6: o += 8; return buf.readDoubleBE(o - 8)
      case 7: {
        const len = buf.readInt32BE(o)
        o += 4 + len
        return buf.subarray(o - len, o)
      }
      case 8: return readString()
      case 9: {
        const itemType = buf.readInt8(o++)
        const len = buf.readInt32BE(o)
        o += 4
        const list = []
        for (let i = 0; i < len; i++) list.push(readPayload(itemType))
        return list
      }
      case 10: {
        const obj = {}
        while (true) {
          const t = buf.readInt8(o++)
          if (t === 0) return obj
          const name = readString()
          obj[name] = readPayload(t)
        }
      }
      case 11: {
        const len = buf.readInt32BE(o)
        o += 4
        const arr = new Int32Array(len)
        for (let i = 0; i < len; i++, o += 4) arr[i] = buf.readInt32BE(o)
        return arr
      }
      case 12: {
        const len = buf.readInt32BE(o)
        o += 4
        const arr = new BigUint64Array(len)
        for (let i = 0; i < len; i++, o += 8) arr[i] = buf.readBigUInt64BE(o)
        return arr
      }
    }
    throw new Error("unknown nbt tag type " + type)
  }
  const type = buf.readInt8(o++)
  readString()
  return readPayload(type)
}

function findDir(world, dimension, kind) {
  const legacy = { overworld: kind, the_nether: `DIM-1/${kind}`, the_end: `DIM1/${kind}` }[dimension]
  for (const candidate of [`dimensions/minecraft/${dimension}/${kind}`].concat(legacy ?? [])) {
    const dir = path.join(world, candidate)
    if (fs.existsSync(dir)) return dir
  }
  return null
}

function openStorage(world, dimension, kind) {
  const dir = findDir(world, dimension, kind)
  const regions = new Map()
  function region(rx, rz) {
    const name = `r.${rx}.${rz}.mca`
    if (!regions.has(name)) {
      if (regions.size >= 4) regions.delete(regions.keys().next().value)
      const file = dir && path.join(dir, name)
      const data = file && fs.existsSync(file) ? fs.readFileSync(file) : null
      regions.set(name, data && data.length >= 8192 ? data : null)
    }
    return regions.get(name)
  }
  function read(cx, cz) {
    const data = region(cx >> 5, cz >> 5)
    if (!data) return null
    const location = data.readUInt32BE(((cx & 31) + (cz & 31) * 32) * 4)
    if (location === 0) return null
    const offset = (location >>> 8) * 4096
    const length = data.readUInt32BE(offset)
    const compression = data.readUInt8(offset + 4)
    if (compression !== 2) throw new Error(`unsupported chunk compression ${compression} for chunk ${cx},${cz} in ${dir}`)
    return parseNbt(zlib.inflateSync(data.subarray(offset + 5, offset + 4 + length)))
  }
  function chunks() {
    const found = []
    if (!dir) return found
    for (const name of fs.readdirSync(dir)) {
      const match = name.match(/^r\.(-?\d+)\.(-?\d+)\.mca$/)
      if (!match) continue
      const rx = Number(match[1])
      const rz = Number(match[2])
      const data = region(rx, rz)
      if (!data) continue
      for (let i = 0; i < 1024; i++) if (data.readUInt32BE(i * 4) !== 0) found.push([(rx << 5) + (i & 31), (rz << 5) + (i >> 5)])
    }
    return found
  }
  return { dir, read, chunks }
}

function stateName(entry) {
  if (typeof entry === "string") return entry
  if (entry[""] !== undefined) return stateName(entry[""])
  const name = entry.id ?? entry.Name
  const properties = entry.properties ?? entry.Properties
  if (name === undefined) throw new Error("palette entry without a block name: " + JSON.stringify(entry))
  if (!properties) return name
  return name + "[" + Object.keys(properties).sort().map(k => k + "=" + properties[k]).join(",") + "]"
}

function stable(value) {
  if (typeof value === "bigint") return value.toString()
  if (ArrayBuffer.isView(value)) return Array.from(value, stable)
  if (Array.isArray(value)) return value.map(stable)
  if (value && typeof value === "object") return Object.fromEntries(Object.keys(value).sort().map(k => [k, stable(value[k])]))
  return value
}

function withoutIgnored(value) {
  if (Array.isArray(value)) return value.map(withoutIgnored)
  if (value && typeof value === "object" && !ArrayBuffer.isView(value)) return Object.fromEntries(Object.keys(value).filter(k => !ignoredEntityFields.has(k)).map(k => [k, withoutIgnored(value[k])]))
  return value
}

function inBox(x, y, z) {
  return x >= x1 && x <= x2 && y >= y1 && y <= y2 && z >= z1 && z <= z2
}

function overlap(min, size, low, high) {
  return Math.max(0, Math.min(min + size - 1, high) - Math.max(min, low) + 1)
}

function sectionStates(section) {
  const palette = section.block_states.palette.map(stateName)
  const data = section.block_states.data
  const ids = new Uint16Array(4096)
  if (!data) return { palette, ids }
  const bits = Math.max(4, Math.ceil(Math.log2(palette.length)))
  const perLong = Math.floor(64 / bits)
  const mask = (1n << BigInt(bits)) - 1n
  for (let index = 0; index < 4096; index++) ids[index] = Number((data[Math.floor(index / perLong)] >> BigInt((index % perLong) * bits)) & mask)
  return { palette, ids }
}

function sameStates(a, b) {
  const paletteA = a.block_states.palette
  const paletteB = b.block_states.palette
  const dataA = a.block_states.data
  const dataB = b.block_states.data
  if (paletteA.length !== paletteB.length || (dataA?.length ?? 0) !== (dataB?.length ?? 0)) return false
  for (let i = 0; i < paletteA.length; i++) if (stateName(paletteA[i]) !== stateName(paletteB[i])) return false
  for (let i = 0; i < (dataA?.length ?? 0); i++) if (dataA[i] !== dataB[i]) return false
  return true
}

function compareBlocks(a, b, cx, cz, result) {
  const sectionsA = new Map(a.sections.filter(s => s.block_states).map(s => [s.Y, s]))
  const sectionsB = new Map(b.sections.filter(s => s.block_states).map(s => [s.Y, s]))
  const columns = overlap(cx << 4, 16, x1, x2) * overlap(cz << 4, 16, z1, z2)
  const ignored = new Set()
  for (const sy of Array.from(new Set(Array.from(sectionsA.keys()).concat(Array.from(sectionsB.keys())))).sort((p, q) => p - q)) {
    const rows = overlap(sy << 4, 16, y1, y2)
    if (!rows) continue
    const sectionA = sectionsA.get(sy)
    const sectionB = sectionsB.get(sy)
    if (!sectionA || !sectionB) throw new Error(`chunk ${cx},${cz} has section ${sy} in only one world`)
    result.blocks += columns * rows
    if (sameStates(sectionA, sectionB)) continue
    const statesA = sectionStates(sectionA)
    const statesB = sectionStates(sectionB)
    for (let index = 0; index < 4096; index++) {
      const stateA = statesA.palette[statesA.ids[index]]
      const stateB = statesB.palette[statesB.ids[index]]
      if (stateA === stateB) continue
      const x = (cx << 4) + (index & 15)
      const y = (sy << 4) + (index >> 8)
      const z = (cz << 4) + ((index >> 4) & 15)
      if (!inBox(x, y, z)) continue
      if (ignoredBlocks.has(stateA.split("[")[0]) || ignoredBlocks.has(stateB.split("[")[0])) {
        ignored.add(`${x},${y},${z}`)
        result.ignored++
        continue
      }
      result.blockDiffs++
      const key = `${stateA} -> ${stateB}`
      result.pairs.set(key, (result.pairs.get(key) ?? 0) + 1)
      if (result.samples.length < 20) result.samples.push(`${x},${y},${z}: ${key}`)
    }
  }
  return ignored
}

function tally(name, itemsA, itemsB, result) {
  const entry = result.lists[name] ??= { compared: 0, diffs: [] }
  const counts = new Map()
  for (const item of itemsA) counts.set(item, (counts.get(item) ?? 0) + 1)
  entry.compared += Math.max(itemsA.length, itemsB.length)
  const onlyB = []
  for (const item of itemsB) {
    const count = counts.get(item) ?? 0
    if (count === 0) onlyB.push(item)
    else if (count === 1) counts.delete(item)
    else counts.set(item, count - 1)
  }
  for (const [item, count] of counts) {
    for (let i = 0; i < count; i++) {
      const [label, dataA] = labelled(item)
      const match = onlyB.findIndex(other => labelled(other)[0] === label)
      if (match < 0 || !dataA) {
        entry.diffs.push("only in A: " + item)
        continue
      }
      const dataB = labelled(onlyB.splice(match, 1)[0])[1]
      const changed = Array.from(new Set(Object.keys(dataA).concat(Object.keys(dataB)))).filter(k => JSON.stringify(dataA[k]) !== JSON.stringify(dataB[k]))
      entry.diffs.push(`changed: ${label} ` + changed.map(k => `${k}: ${JSON.stringify(dataA[k])} -> ${JSON.stringify(dataB[k])}`).join("; "))
    }
  }
  for (const item of onlyB) entry.diffs.push("only in B: " + item)
}

function labelled(item) {
  const at = item.indexOf(" {")
  return at < 0 ? [item, null] : [item.slice(0, at), JSON.parse(item.slice(at + 1))]
}

function blockEntities(chunk, ignored) {
  return (chunk.block_entities ?? []).filter(e => inBox(e.x, e.y, e.z) && !ignored.has(`${e.x},${e.y},${e.z}`)).map(({ x, y, z, ...data }) => `${x},${y},${z} ${JSON.stringify(stable(data))}`)
}

function ticks(chunk, key) {
  return (chunk[key] ?? []).filter(t => inBox(t.x, t.y, t.z)).map(({ x, y, z, ...data }) => `${x},${y},${z} ${JSON.stringify(stable(data))}`)
}

function starts(chunk) {
  return Object.entries(chunk.structures?.starts ?? {}).filter(([, start]) => start.id !== "INVALID").map(([id, start]) => `${id} ${JSON.stringify(stable(start))}`)
}

function postProcessing(chunk, cx, cz) {
  const positions = []
  const lists = chunk.PostProcessing ?? []
  for (let i = 0; i < lists.length; i++) {
    for (const packed of lists[i]) {
      const x = (cx << 4) + (packed & 15)
      const y = ((chunk.yPos + i) << 4) + ((packed >> 4) & 15)
      const z = (cz << 4) + ((packed >> 8) & 15)
      if (inBox(x, y, z)) positions.push(`${x},${y},${z}`)
    }
  }
  return positions
}

function entities(storage, cx, cz) {
  const chunk = storage.read(cx, cz)
  return (chunk?.Entities ?? []).filter(e => inBox(Math.floor(e.Pos[0]), Math.floor(e.Pos[1]), Math.floor(e.Pos[2]))).map(({ id, Pos, ...data }) => `${id} ${Pos.join(",")} ${JSON.stringify(stable(withoutIgnored(data)))}`)
}

function compareDimension(dimension) {
  const regionA = openStorage(worldA, dimension, "region")
  const regionB = openStorage(worldB, dimension, "region")
  if (!regionA.dir && !regionB.dir && !strict) return null
  if (!regionA.dir || !regionB.dir) throw new Error(`no ${dimension} region folder in ${regionA.dir ? worldB : worldA}`)
  const entitiesA = openStorage(worldA, dimension, "entities")
  const entitiesB = openStorage(worldB, dimension, "entities")
  const result = { chunks: 0, onlyA: [], onlyB: [], blocks: 0, blockDiffs: 0, ignored: 0, pairs: new Map(), samples: [], lists: {}, byArea: new Map() }
  const positions = []
  const labels = new Map()
  if (areas) {
    for (const { rect: [ax1, az1, ax2, az2], label } of areas.filter(area => area.dimension === dimension)) {
      for (let cx = ax1; cx <= ax2; cx++) {
        for (let cz = az1; cz <= az2; cz++) {
          const key = `${cx},${cz}`
          if (!labels.has(key)) {
            labels.set(key, [])
            positions.push([cx, cz])
          }
          labels.get(key).push(label)
        }
      }
    }
  } else if (strict) {
    for (let cx = cx1; cx <= cx2; cx++) for (let cz = cz1; cz <= cz2; cz++) positions.push([cx, cz])
  } else {
    const seen = new Set()
    for (const [cx, cz] of regionA.chunks().concat(regionB.chunks())) {
      if (cx < cx1 || cx > cx2 || cz < cz1 || cz > cz2 || seen.has(`${cx},${cz}`)) continue
      if (cx >= sx1 && cx <= sx2 && cz >= sz1 && cz <= sz2) continue
      seen.add(`${cx},${cz}`)
      positions.push([cx, cz])
    }
    positions.sort((p, q) => (p[0] >> 5) - (q[0] >> 5) || (p[1] >> 5) - (q[1] >> 5) || p[0] - q[0] || p[1] - q[1])
  }
  for (const [cx, cz] of positions) {
    const a = regionA.read(cx, cz)
    const b = regionB.read(cx, cz)
    const fullA = a?.Status === "minecraft:full"
    const fullB = b?.Status === "minecraft:full"
    if (strict && (!fullA || !fullB)) throw new Error(`chunk ${cx},${cz} is ${(fullA ? b : a)?.Status ?? "not generated"} in ${fullA ? worldB : worldA}`)
    if (areas && !fullA && !fullB) throw new Error(`area chunk ${cx},${cz} in ${dimension} is not fully generated in either world`)
    if (!fullA && !fullB) continue
    if (!fullA || !fullB) {
      (fullA ? result.onlyA : result.onlyB).push(`${cx},${cz}`)
      continue
    }
    const before = differences(result)
    result.chunks++
    const ignored = compareBlocks(a, b, cx, cz, result)
    tally("block entities", blockEntities(a, ignored), blockEntities(b, ignored), result)
    if (checks.starts) tally("structure starts", starts(a), starts(b), result)
    if (checks.entities) tally("entities", entities(entitiesA, cx, cz), entities(entitiesB, cx, cz), result)
    if (checks.blockTicks) tally("block ticks", ticks(a, "block_ticks"), ticks(b, "block_ticks"), result)
    if (checks.fluidTicks) tally("fluid ticks", ticks(a, "fluid_ticks"), ticks(b, "fluid_ticks"), result)
    if (checks.postProcessing) tally("post processing positions", postProcessing(a, cx, cz), postProcessing(b, cx, cz), result)
    const found = differences(result) - before
    if (found) for (const label of labels.get(`${cx},${cz}`) ?? []) result.byArea.set(label, (result.byArea.get(label) ?? 0) + found)
  }
  return result
}

function differences(result) {
  return result.blockDiffs + Object.values(result.lists).reduce((sum, entry) => sum + entry.diffs.length, 0)
}

function clip(text) {
  return text.length > 400 ? text.slice(0, 400) + "..." : text
}

let different = false
for (const dimension of dimensions) {
  const result = compareDimension(dimension)
  if (!result) {
    console.log(`${dimension}: not in either world`)
    continue
  }
  console.log(`${dimension}: ${result.chunks} chunks compared`)
  if (result.onlyA.length) console.log(`  ${result.onlyA.length} chunks fully generated only in A: ${result.onlyA.slice(0, 10).join(" ")}`)
  if (result.onlyB.length) console.log(`  ${result.onlyB.length} chunks fully generated only in B: ${result.onlyB.slice(0, 10).join(" ")}`)
  console.log(`  ${result.blocks} blocks compared, ${result.blockDiffs} differ` + (result.ignored ? `, ${result.ignored} ignored` : ""))
  for (const [key, count] of Array.from(result.pairs).sort((p, q) => q[1] - p[1])) console.log(`    ${count}x ${key}`)
  if (result.samples.length) console.log("  first differences:\n    " + result.samples.join("\n    "))
  for (const [name, entry] of Object.entries(result.lists)) {
    console.log(`  ${entry.compared} ${name} compared, ${entry.diffs.length} differ`)
    if (entry.diffs.length) console.log("    " + entry.diffs.slice(0, 10).map(clip).join("\n    "))
  }
  if (result.byArea.size) console.log("  differences by area:\n    " + Array.from(result.byArea).sort((p, q) => q[1] - p[1]).map(([label, count]) => `${count} in ${label}`).join("\n    "))
  if (result.onlyA.length || result.onlyB.length || result.blockDiffs || Object.values(result.lists).some(entry => entry.diffs.length)) different = true
}
process.exit(different ? 1 : 0)
