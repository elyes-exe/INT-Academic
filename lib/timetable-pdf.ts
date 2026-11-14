export type TimetablePdfEntry = {
  day: string;
  time: string;
  subject: string;
  teacher: string;
  classroom: string;
};

const slots = ['08:00 - 09:30', '09:30 - 11:00', '11:00 - 12:30', '12:30 - 14:00', '14:00 - 15:30', '15:30 - 17:00'];
const days = [
  { key: 'Monday', label: 'Lundi' },
  { key: 'Tuesday', label: 'Mardi' },
  { key: 'Wednesday', label: 'Mercredi' },
  { key: 'Thursday', label: 'Jeudi' },
  { key: 'Friday', label: 'Vendredi' },
];

type PngLogo = { width: number; height: number; hexData: string };

function pdfText(value: string) {
  return value.normalize('NFKD').replace(/[\u0300-\u036f]/g, '').replace(/[^\x20-\x7e]/g, '?')
    .replace(/\\/g, '\\\\').replace(/\(/g, '\\(').replace(/\)/g, '\\)');
}

async function loadIntLogo(): Promise<PngLogo | null> {
  try {
    const response = await fetch('/logo.png');
    if (!response.ok) return null;
    const png = new Uint8Array(await response.arrayBuffer());
    const signature = [137, 80, 78, 71, 13, 10, 26, 10];
    if (!signature.every((byte, index) => png[index] === byte)) return null;

    const view = new DataView(png.buffer, png.byteOffset, png.byteLength);
    const width = view.getUint32(16);
    const height = view.getUint32(20);
    const bitDepth = png[24];
    const colorType = png[25];
    if (bitDepth !== 8 || colorType !== 2 || png[28] !== 0) return null;

    const imageChunks: Uint8Array[] = [];
    let offset = 8;
    while (offset + 12 <= png.length) {
      const length = view.getUint32(offset);
      const type = String.fromCharCode(...png.subarray(offset + 4, offset + 8));
      if (offset + 12 + length > png.length) return null;
      if (type === 'IDAT') imageChunks.push(png.subarray(offset + 8, offset + 8 + length));
      offset += length + 12;
      if (type === 'IEND') break;
    }

    const compressedLength = imageChunks.reduce((total, chunk) => total + chunk.length, 0);
    if (!width || !height || compressedLength === 0) return null;
    const compressed = new Uint8Array(compressedLength);
    let cursor = 0;
    for (const chunk of imageChunks) {
      compressed.set(chunk, cursor);
      cursor += chunk.length;
    }
    const hexData = Array.from(compressed, (byte) => byte.toString(16).padStart(2, '0')).join('').toUpperCase();
    return { width, height, hexData };
  } catch {
    return null;
  }
}

function getWeekDates(today: Date) {
  const monday = new Date(today.getFullYear(), today.getMonth(), today.getDate());
  monday.setDate(monday.getDate() - ((monday.getDay() + 6) % 7));
  return days.map((day, index) => {
    const date = new Date(monday);
    date.setDate(monday.getDate() + index);
    return {
      ...day,
      date: new Intl.DateTimeFormat('fr-FR', { day: '2-digit', month: '2-digit' }).format(date),
      dateValue: date,
    };
  });
}

export async function createTimetablePdf(
  className: string,
  entries: TimetablePdfEntry[],
  academicYear = '2026-2027',
) {
  const logo = await loadIntLogo();
  const commands: string[] = [];
  const pageWidth = 1400;
  const pageHeight = 850;
  const left = 60;
  const tableWidth = 1280;
  const timeWidth = 180;
  const dayWidth = (tableWidth - timeWidth) / days.length;
  const weekDates = getWeekDates(new Date());
  const firstDate = weekDates[0].dateValue;
  const lastDate = weekDates[weekDates.length - 1].dateValue;
  const dateRange = `${new Intl.DateTimeFormat('fr-FR').format(firstDate)} - ${new Intl.DateTimeFormat('fr-FR').format(lastDate)}`;
  const displayYear = academicYear.replace('-', '/');

  const drawText = (
    text: string,
    x: number,
    y: number,
    size = 12,
    bold = false,
    align: 'left' | 'center' | 'right' = 'left',
    maxWidth?: number,
  ) => {
    const safeText = pdfText(text);
    const naturalWidth = safeText.length * size * (bold ? 0.68 : 0.60);
    const horizontalScale = maxWidth ? Math.min(100, (maxWidth / naturalWidth) * 100) : 100;
    const displayedWidth = naturalWidth * horizontalScale / 100;
    const textX = align === 'center' ? x - displayedWidth / 2 : align === 'right' ? x - displayedWidth : x;
    commands.push(`0.18 0.19 0.20 rg BT ${horizontalScale.toFixed(2)} Tz /${bold ? 'F2' : 'F1'} ${size} Tf 1 0 0 1 ${textX.toFixed(2)} ${y} Tm (${safeText}) Tj ET`);
  };

  const drawRect = (x: number, y: number, width: number, height: number, fill: string, stroke = '0.70 0.70 0.70') => {
    commands.push(`${fill} rg ${x} ${y} ${width} ${height} re f ${stroke} RG 0.8 w ${x} ${y} ${width} ${height} re S`);
  };

  const drawLine = (x1: number, y1: number, x2: number, y2: number) => {
    commands.push(`0.70 0.70 0.70 RG 0.8 w ${x1} ${y1} m ${x2} ${y2} l S`);
  };

  const logoX = left;
  const logoY = 732;
  const logoSize = 94;
  if (logo) {
    commands.push(`q ${logoSize} 0 0 ${logoSize} ${logoX} ${logoY} cm /Logo Do Q`);
  } else {
    drawText('INT', logoX, logoY + 40, 34, true);
    drawText('ACADEMIC', logoX, logoY + 22, 10, true);
  }

  const centerX = pageWidth / 2;
  drawText('Emploi du Temps', centerX, 790, 29, true, 'center');
  drawText(className, centerX, 754, 22, true, 'center');
  drawText(`Annee Universitaire: ${displayYear}`, pageWidth - left, 786, 18, true, 'right');
  drawText(dateRange, pageWidth - left, 758, 17, true, 'right');

  const tableTop = 680;
  const headerHeight = 62;
  const rowHeight = 77;
  const gridTop = tableTop - headerHeight;
  const tableBottom = gridTop - rowHeight * slots.length;
  drawRect(left, gridTop, tableWidth, headerHeight, '0.96 0.97 0.98');
  drawText('HORAIRES', left + timeWidth / 2, gridTop + 36, 15, true, 'center');
  weekDates.forEach((day, index) => {
    const center = left + timeWidth + dayWidth * index + dayWidth / 2;
    drawText(day.label, center, gridTop + 38, 16, true, 'center');
    drawText(day.date, center, gridTop + 16, 13, true, 'center');
  });

  for (let column = 0; column <= days.length; column += 1) {
    const x = left + timeWidth + dayWidth * column;
    drawLine(x, tableBottom, x, tableTop);
  }
  drawLine(left, gridTop, left + tableWidth, gridTop);
  drawLine(left, tableTop, left + tableWidth, tableTop);
  drawLine(left, tableBottom, left + tableWidth, tableBottom);

  const slotAliases = (time: string) => time.replace(/\s+/g, '').replace(/–/g, '-');
  slots.forEach((slot, row) => {
    const rowTop = gridTop - row * rowHeight;
    const rowBottom = rowTop - rowHeight;
    drawLine(left, rowBottom, left + tableWidth, rowBottom);
    drawText(slot, left + timeWidth / 2, rowBottom + rowHeight / 2 - 5, 15, true, 'center');

    days.forEach((day, column) => {
      const entry = entries.find((item) =>
        item.day.toLowerCase() === day.key.toLowerCase() && slotAliases(item.time) === slotAliases(slot),
      );
      if (!entry) return;

      const cellX = left + timeWidth + dayWidth * column;
      const inset = 7;
      const cellHeight = rowHeight - inset * 2;
      drawRect(cellX + inset, rowBottom + inset, dayWidth - inset * 2, cellHeight, '0.91 0.91 0.91', '0.66 0.66 0.66');

      const center = cellX + dayWidth / 2;
      const title = entry.subject.trim().toLocaleUpperCase();
      const textMaxWidth = dayWidth - 32;
      const subjectWords = title.split(/\s+/);
      const subjectLines = [''];
      for (const word of subjectWords) {
        const current = subjectLines[subjectLines.length - 1];
        if (current && `${current} ${word}`.length > 25 && subjectLines.length < 2) subjectLines.push(word);
        else subjectLines[subjectLines.length - 1] = current ? `${current} ${word}` : word;
      }
      if (subjectLines.length === 1) {
        drawText(subjectLines[0], center, rowBottom + 49, 12, true, 'center', textMaxWidth);
      } else {
        drawText(subjectLines[0], center, rowBottom + 55, 11, true, 'center', textMaxWidth);
        drawText(subjectLines[1], center, rowBottom + 42, 11, true, 'center', textMaxWidth);
      }
      const teacherY = subjectLines.length === 1 ? rowBottom + 31 : rowBottom + 27;
      const roomY = subjectLines.length === 1 ? rowBottom + 14 : rowBottom + 12;
      if (entry.teacher.trim()) drawText(entry.teacher, center, teacherY, 11, false, 'center', textMaxWidth);
      const roomAndTime = `${entry.classroom ? `${entry.classroom} | ` : ''}${slot.replace(' - ', ' - ')}`;
      drawText(roomAndTime, center, roomY, 10, false, 'center', textMaxWidth);
    });
  });

  drawText(`Edite le ${new Intl.DateTimeFormat('fr-FR', { dateStyle: 'short', timeStyle: 'short' }).format(new Date())}`, left, 83, 10);
  drawText('Page 1/1', pageWidth - left, 83, 10, false, 'right');
  drawLine(left, 98, pageWidth - left, 98);

  const stream = `${commands.join('\n')}\n`;
  const objects = [
    '<< /Type /Catalog /Pages 2 0 R >>',
    '<< /Type /Pages /Kids [3 0 R] /Count 1 >>',
    `<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${pageWidth} ${pageHeight}] /Resources << /Font << /F1 4 0 R /F2 5 0 R >>${logo ? ' /XObject << /Logo 7 0 R >>' : ''} >> /Contents 6 0 R >>`,
    '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>',
    '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>',
    `<< /Length ${stream.length} >>\nstream\n${stream}endstream`,
  ];
  if (logo) {
    objects.push(`<< /Type /XObject /Subtype /Image /Width ${logo.width} /Height ${logo.height} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter [/ASCIIHexDecode /FlateDecode] /DecodeParms [null << /Predictor 15 /Colors 3 /BitsPerComponent 8 /Columns ${logo.width} >>] /Length ${logo.hexData.length + 1} >>\nstream\n${logo.hexData}>\nendstream`);
  }

  let pdf = '%PDF-1.4\n';
  const offsets = [0];
  objects.forEach((object, index) => {
    offsets.push(pdf.length);
    pdf += `${index + 1} 0 obj\n${object}\nendobj\n`;
  });
  const xrefOffset = pdf.length;
  pdf += `xref\n0 ${objects.length + 1}\n0000000000 65535 f \n`;
  for (const offset of offsets.slice(1)) pdf += `${String(offset).padStart(10, '0')} 00000 n \n`;
  pdf += `trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xrefOffset}\n%%EOF`;
  return new Blob([pdf], { type: 'application/pdf' });
}
