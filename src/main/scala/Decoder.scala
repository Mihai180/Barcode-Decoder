import Types.{Bit, Digit, Even, Odd, NoParity, One, Parity, Pixel, Str, Zero}
import scala.collection.immutable

object Decoder {
  // TODO 1.1
  def toBit(s: Char): Bit = { // Conversie de la char la Bit
    s match {
      case '0' => Zero
      case '1' => One
    }
  }
  def toBit(s: Int): Bit = { // Conversie de la int la Bit
    s match {
      case 0 => Zero
      case 1 => One
    }
  }

  // TODO 1.2
  def complement(c: Bit): Bit = { // Complementul unui Bit
    c match {
      case Zero => One
      case One => Zero
    }
  }

  // TODO 1.3
  val LStrings: List[String] = List("0001101", "0011001", "0010011", "0111101", "0100011",
    "0110001", "0101111", "0111011", "0110111", "0001011")
  // Transformă codificările L (lista de stringuri binare) în liste de biți pentru cifrele 0–9
  val leftOddList: List[List[Bit]] = LStrings.map(_.toList.map(toBit)) // codificări L
  // Din codificările L derivă codificările R (complementul L)
  val rightList: List[List[Bit]] = leftOddList.map(_.map(complement)) // codificări R
  // Din codificările L derivă codificările G (inversul codificării L)
  val leftEvenList: List[List[Bit]] = rightList.map(_.reverse)// codificări G
  
  // TODO 1.4
  def group[A](l: List[A]): List[List[A]] = { // Grupare pentru elementele consecutive egale
    l match {
      case Nil => Nil
      case x :: xs =>
        val (head, tail): (List[A], List[A]) = l.span(element => element == x) // Span returnează (lista de elemente egale, restul listei)
        head :: group(tail) // Adaugă grupul la lista de grupuri
    }
  }
  
  // TODO 1.5
  def runLength[A](l: List[A]): List[(Int, A)] = { // Codificare Run-Length: (lungime, valoare)
    group(l).map(lp => (lp.length, lp.head))
  }
  
  case class RatioInt(n: Int, d: Int) extends Ordered[RatioInt] {
    require(d != 0, "Denominator cannot be zero")
    private val gcd = BigInt(n).gcd(BigInt(d)).toInt
    val a = n / gcd // numărător
    val b = d / gcd // numitor

    override def toString: String = s"$a/$b"

    override def equals(obj: Any): Boolean = obj match {
      case that: RatioInt => this.a.abs == that.a.abs &&
        this.b.abs == that.b.abs &&
        this.a.sign * this.b.sign == that.a.sign * that.b.sign
      case _ => false
    }

    // TODO 2.1
    def -(other: RatioInt): RatioInt = { // Scădere între fracții
      RatioInt(this.a * other.b - other.a * this.b, this.b * other.b)
    }
    def +(other: RatioInt): RatioInt = { // Adunare între fracții
      RatioInt(this.a * other.b + other.a * this.b, this.b * other.b)
    }
    def *(other: RatioInt): RatioInt = { // Înmulțire între fracții
      RatioInt(this.a * other.a, this.b * other.b)
    }
    def /(other: RatioInt): RatioInt = { // Împărțire între fracții
      RatioInt(this.a * other.b, this.b * other.a)
    }

    // TODO 2.2
    def compare(other: RatioInt): Int = { // Comparare între fracții
      if (this.a * other.b < other.a * this.b) -1
      else if (this.a * other.b > other.a * this.b) 1
      else 0
    }
  }
  
  // TODO 3.1
  def scaleToOne[A](l: List[(Int, A)]): List[(RatioInt, A)] = { // Scalare la 1
    val total: Int = l.map(_._1).sum // Suma lungimilor
    l.map(x => (RatioInt(x._1, total), x._2)) // Fiecare (lungime / total) devine fracție și al doilea element rămâne același
  }

  // TODO 3.2
  def scaledRunLength(l: List[(Int, Bit)]): (Bit, List[RatioInt]) = { // Transformă RLE într-un SRL (bit de început + proporții)
    val firstBit: Bit = l.head._2 // Bitul de start
    val ratio: List[RatioInt] = scaleToOne(l).map(x => x._1) // Extrage doar proporțiile
    (firstBit, ratio)
  }
  
  // TODO 3.3
  def toParities(s: Str): List[Parity] = { // Transformă un string de parități ('L', 'G') în tipuri de paritate
    s.map {
      case 'G' => Even
      case 'L' => Odd
      case _ => NoParity
    }
  }
  
  // TODO 3.4
  val PStrings: List[String] = List("LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG",
    "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL")
  val leftParityList: List[List[Parity]] = PStrings.map(s => toParities(s.toList)) // Conversie la List[Parity]

  // TODO 3.5
  type SRL = (Bit, List[RatioInt])
  val leftOddSRL:  List[SRL] = leftOddList.map(l => scaledRunLength(runLength(l))) // Transformă fiecare codificare L (Odd) într-un format SRL, aplicând întâi codificare RLE, apoi normalizare
  val leftEvenSRL:  List[SRL] = leftEvenList.map(l => scaledRunLength(runLength(l))) // Transformă fiecare codificare G (Even) în SRL
  val rightSRL:  List[SRL] = rightList.map(l => scaledRunLength(runLength(l))) // Transformă fiecare codificare R în SRL

  // TODO 4.1
  def distance(l1: SRL, l2: SRL): RatioInt = { // Calculează distanța între două codificări SRL
    if (l1._1 != l2._1) RatioInt(100, 1) // Cazul în care bitul de start este diferit
    else {
      // Compară element cu element din cele două liste de proporții
      val dif: List[RatioInt] = l1._2.zip(l2._2).map {
        (x, y) => val d: RatioInt = x - y // Scad proporțiile
         if (d.a < 0) RatioInt(-d.a, d.b) // Ia valoarea absolută
         else d
      }
      dif.foldLeft(RatioInt(0, 1))(_ + _) // Adună toate diferențele pentru a obține distanța totală
    }
  }
  
  // TODO 4.2
  def bestMatch(SRL_Codes: List[SRL], digitCode: SRL): (RatioInt, Digit) = { // Găsește cea mai apropiată cifră dintr-o listă de coduri SRL
    SRL_Codes.zipWithIndex.map { // Asociază fiecărui cod standard distanța față de codul observat și cifra asociată (indexul în listă)
      (srl, digit) => (distance(srl, digitCode), digit) // Asociază fiecare cod SRL cu un index de cifră
    }.minBy(_._1) // Găsește cel mai mic element (cea mai apropiată distanță)
  }
  
  // TODO 4.3
  def bestLeft(digitCode: SRL): (Parity, Digit) = { // Alege între codificare L (Odd) sau G (Even) pentru o cifră
    val odd: (RatioInt, Digit) = bestMatch(leftOddSRL, digitCode) // Caută potrivirea în lista codificărilor L
    val even: (RatioInt, Digit) = bestMatch(leftEvenSRL, digitCode) // Caută potrivirea în lista codificărilor G
    if (odd._1 < even._1) (Odd, odd._2) // Alege codificarea cu distanță mai mică și returnează și paritatea asociată
    else (Even, even._2)
  }
  
  // TODO 4.4
  def bestRight(digitCode: SRL): (Parity, Digit) = { // Codificare R pentru partea dreaptă (doar NoParity)
    val bestM: (RatioInt, Digit) = bestMatch(rightSRL, digitCode) // Caută în codificările R (doar una per cifră)
    (NoParity, bestM._2) // Codificările R nu au paritate, deci NoParity
  }

  def chunkWith[A](f: List[A] => (List[A], List[A]))(l: List[A]): List[List[A]] = {
    l match {
      case Nil => Nil
      case _ =>
        val (h, t) = f(l)
        h :: chunkWith(f)(t)
    }
  }
  
  def chunksOf[A](n: Int)(l: List[A]): List[List[A]] =
    chunkWith((l: List[A]) => l.splitAt(n))(l)

  // TODO 4.5
  def findLast12Digits(rle:  List[(Int, Bit)]): List[(Parity, Digit)] = { // Extrage cifrele 2–13 dintr-un cod de bare complet
    if (rle.length != 59) Nil // Trebuie să aibă exact 59 de segmente
    else {
      val left: List[(Int, Bit)] = rle.drop(3).take(24) // Ignoră primele 3 bare (start), ia următoarele 24 pentru cifrele 2–7
      val right: List[(Int, Bit)] = rle.drop(3 + 24 + 5).take(24) // după 3 + 24 + 5 (start + stânga + centru), ia 24 pentru cifrele 8–13
      // Grupează în câte 4 bare fiecare cifră și identifică cifra și paritatea (L/G)
      val leftD : List[(Parity, Digit)] = chunksOf(4)(left).map(bars => bestLeft(scaledRunLength(bars)))
      val rightD : List[(Parity, Digit)] = chunksOf(4)(right).map(bars => bestRight(scaledRunLength(bars)))
      leftD ++ rightD // Reunește cifrele stânga + dreapta
    }
  }

  // TODO 4.6
  def firstDigit(l: List[(Parity, Digit)]): Option[Digit] = { // Identifică prima cifră pe baza parității primelor 6 cifre (2–7)
    if (l.length < 6) None // Are nevoie de primele 6 cifre pentru a determina prima cifră
    else {
      val left: List[Parity] = l.take(6).map(_._1) // Extrage paritățile
      // Căută în șabloanele de paritate predefinite care se potrivește
      leftParityList.zipWithIndex.find {
        (pattern, index) =>
          pattern == left // Caută paritatea în șablonul cunoscut
      } match {
        case Some((_, index)) => Some(index) // Indexul este cifra de paritate
        case None => None
      }
    }
  }

  // TODO 4.7
  def checkDigit(l: List[Digit]): Digit = {
    // Calculează suma ponderată: poziții impare *1, pare *3
    val sum: Int = l.zipWithIndex.map { case (d, i) =>
      val weight: Int = if (i % 2 == 0) 1 else 3
      d * weight
    }.sum

    (10 - (sum % 10)) % 10 // Cifra de control: cât lipsește până la următorul multiplu de 10
  }
  
  // TODO 4.8
  def verifyCode(code: List[(Parity, Digit)]): Option[String] = { // Verifică dacă cele 13 cifre ale codului sunt valide
    if (code.length != 13) None // Trebuie să aibă exact 13 cifre
    else {
      val digits: List[Digit] = code.map(_._2) // Extrage doar cifrele
      if (checkDigit(digits.take(12)) != digits(12)) None // Verifică cifra de control
      else {
        firstDigit(code.slice(1, 7)) match { // Verifică dacă cifra de paritate se potrivește cu cele 6 parități
          case Some(fd) if fd == digits.head => Some(digits.mkString) // Dacă da, cod valid
          case _ => None
        }
      }
    }
  }
  
  // TODO 4.9
  def solve(rle:  List[(Int, Bit)]): Option[String] = {
    // Decodificare completă a unui cod de bare valid dintr-un rând RLE
    if (rle.length != 59) None // Trebuie să fie exact 59 de segmente
    else {
      val last12: List[(Parity, Digit)] = findLast12Digits(rle) // Extrage cifrele 2–13
      firstDigit(last12) match { // Determină cifra de paritate
        case Some(fd) =>
          val fullCode: List[(Parity, Digit)] = ((NoParity, fd) :: last12) // Reconstruiește lista completă de 13 cifre
          verifyCode(fullCode) // Verifică dacă este valid
        case None => None
      }
    }
  }
  
  def checkRow(row: List[Pixel]): List[List[(Int, Bit)]] = {
    val rle = runLength(row);

    def condition(sl: List[(Int, Pixel)]): Boolean = {
      if (sl.isEmpty) false
      else if (sl.size < 59) false
      else sl.head._2 == 1 &&
        sl.head._1 == sl.drop(2).head._1 &&
        sl.drop(56).head._1 == sl.drop(58).head._1
    }

    rle.sliding(59, 1)
      .filter(condition)
      .toList
      .map(_.map(pair => (pair._1, toBit(pair._2))))
  }
}


